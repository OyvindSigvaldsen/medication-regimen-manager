package app.timeline.symptoms;

import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.function.Function;
import java.util.stream.Collectors;

import app.timeline.symptoms.SymptomGroup.Symptom;

import org.springframework.beans.factory.InitializingBean;
import org.springframework.boot.context.properties.bind.Bindable;
import org.springframework.boot.context.properties.bind.Binder;
import org.springframework.core.env.Environment;
import org.springframework.stereotype.Component;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;

/** Makes the groups and system symptoms in the database match config/symptoms.yaml, each time the app starts. */
@Component
class SymptomCatalog implements InitializingBean {

	/** The label on the timeline has little room. */
	private static final int MAX_SHORT_NAME = 5;

	/** A group in the config file. Its short name identifies it, so the name can be changed. */
	record GroupConfig(String name, String shortName, List<String> symptoms) {

		GroupConfig {
			symptoms = symptoms == null ? List.of() : symptoms;
		}

		private boolean has(String symptom) {
			return symptoms.stream().anyMatch(symptom::equalsIgnoreCase);
		}

	}

	private final SymptomRepository symptoms;

	private final TransactionTemplate transaction;

	private final Environment environment;

	SymptomCatalog(SymptomRepository symptoms, PlatformTransactionManager transactions, Environment environment) {
		this.symptoms = symptoms;
		this.transaction = new TransactionTemplate(transactions);
		this.environment = environment;
	}

	@Override
	public void afterPropertiesSet() {
		sync(read(environment));
	}

	static List<GroupConfig> read(Environment environment) {
		return Binder.get(environment)
			.bind("symptom-groups", Bindable.listOf(GroupConfig.class))
			.orElseGet(List::of);
	}

	void sync(List<GroupConfig> groups) {
		validate(groups);
		transaction.executeWithoutResult(status -> {
			removeMissing(groups);
			for (int i = 0; i < groups.size(); i++) {
				GroupConfig group = groups.get(i);
				long id = symptoms.saveGroup(group.name(), group.shortName(), i + 1);
				for (int j = 0; j < group.symptoms().size(); j++) {
					symptoms.savePredefined(id, group.symptoms().get(j), j + 1);
				}
			}
		});
	}

	/** Nothing the user has recorded or added is deleted. A recorded symptom becomes the user's own instead. */
	private void removeMissing(List<GroupConfig> groups) {
		int position = groups.size();
		for (SymptomGroup stored : symptoms.findGroups()) {
			GroupConfig wanted = groups.stream()
				.filter(g -> g.shortName().equals(stored.shortName()))
				.findFirst()
				.orElse(null);
			boolean empty = true;
			for (Symptom symptom : stored.symptoms()) {
				boolean missing = symptom.predefined() && (wanted == null || !wanted.has(symptom.name()));
				if (missing && !symptom.recorded()) {
					symptoms.deletePredefined(symptom.id());
					continue;
				}
				if (missing) {
					symptoms.makeOwn(symptom.id());
				}
				empty = false;
			}
			if (wanted != null) {
				continue;
			}
			if (empty) {
				symptoms.deleteGroup(stored.id());
				continue;
			}
			groups.stream().filter(g -> g.name().equals(stored.name())).findFirst().ifPresent(g -> {
				throw invalid("“" + g.name() + "” is already in use with the short name " + stored.shortName()
						+ ". Keep that short name.");
			});
			symptoms.moveGroup(stored.id(), ++position);
		}
	}

	static void validate(List<GroupConfig> groups) {
		if (groups.isEmpty()) {
			throw invalid("It has no symptom-groups.");
		}
		for (GroupConfig group : groups) {
			if (blank(group.name()) || blank(group.shortName())) {
				throw invalid("Every group needs a name and a short-name.");
			}
			if (group.shortName().length() > MAX_SHORT_NAME) {
				throw invalid("The short name " + group.shortName() + " can have at most " + MAX_SHORT_NAME
						+ " characters.");
			}
			if (group.symptoms().stream().anyMatch(SymptomCatalog::blank)) {
				throw invalid(group.name() + " has a symptom without a name.");
			}
			rejectDuplicates(group.symptoms(), Function.identity());
		}
		rejectDuplicates(groups, GroupConfig::name);
		rejectDuplicates(groups, GroupConfig::shortName);
	}

	private static <T> void rejectDuplicates(List<T> items, Function<T, String> name) {
		var seen = new HashSet<String>();
		String twice = items.stream()
			.map(name)
			.filter(n -> !seen.add(n.toLowerCase(Locale.ROOT)))
			.collect(Collectors.joining(", "));
		if (!twice.isEmpty()) {
			throw invalid("Listed twice: " + twice + ".");
		}
	}

	private static boolean blank(String text) {
		return text == null || text.isBlank();
	}

	private static IllegalStateException invalid(String reason) {
		return new IllegalStateException("The symptom config file cannot be used. " + reason);
	}

}
