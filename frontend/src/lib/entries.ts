import type { HabitEntry } from './habits.ts';
import type { RegimenEntry } from './regimen.ts';
import type { SymptomEntry } from './symptoms.ts';

export type TimelineEntry = RegimenEntry | SymptomEntry | HabitEntry;
