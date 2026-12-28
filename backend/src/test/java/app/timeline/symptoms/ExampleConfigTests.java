package app.timeline.symptoms;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.tuple;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.stream.Stream;

import app.timeline.symptoms.SymptomCatalog.GroupConfig;

import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.MethodSource;
import org.springframework.boot.env.YamlPropertySourceLoader;
import org.springframework.core.env.StandardEnvironment;
import org.springframework.core.io.FileSystemResource;

/** Checks that every example in config can be used as it is and follows the standard format. */
class ExampleConfigTests {

	static List<Path> examples() throws IOException {
		try (Stream<Path> files = Files.list(Path.of("../config"))) {
			return files.filter(f -> f.toString().endsWith(".example.yaml")).sorted().toList();
		}
	}

	@ParameterizedTest
	@MethodSource("examples")
	void followsTheStandardFormat(Path file) throws IOException {
		var environment = new StandardEnvironment();
		new YamlPropertySourceLoader().load("example", new FileSystemResource(file))
			.forEach(environment.getPropertySources()::addLast);

		List<GroupConfig> groups = SymptomCatalog.read(environment);

		SymptomCatalog.validate(groups);
		assertThat(groups).hasSizeGreaterThan(2);
		assertThat(groups.subList(groups.size() - 2, groups.size())).extracting(GroupConfig::name, GroupConfig::shortName)
			.containsExactly(tuple("Side effects", "SIDE"), tuple("Other", "OTH"));
		assertThat(groups.getLast().symptoms()).isEmpty();
		assertThat(groups.subList(0, groups.size() - 1)).allSatisfy(g -> assertThat(g.symptoms()).isNotEmpty());
		assertThat(groups).extracting(GroupConfig::shortName).allMatch(name -> name.matches("[A-Z]{2,5}"));
		assertThat(Files.readAllLines(file)).startsWith("# yaml-language-server: $schema=./symptoms.schema.json");
	}

}
