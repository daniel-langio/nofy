# 0001. New value types are immutable

Date: 2026-12-20. Status: Accepted.

## Context

The engine's data classes (`CharacterBuild`, `PoseDefinition`...) are Lombok `@Getter @NoArgsConstructor` classes filled by libGDX `Json` through reflection. Gameplay state that is shared between players and replayed by cutscenes must not change behind a system's back.

## Decision

- New domain values (world state, events, commands, cutscene steps, inventory) are records or `@Value` classes with builders. A change is a copy with the new property.
- Data classes read from JSON keep non-final fields filled by libGDX and expose getters only: libGDX `Json` and the GWT module need the no-argument constructor. No setter is added.
- No raw `Map<String, String>` carries a business notion: a class names it.
- Static helpers do not hold logic; a class with a collaborator does.

## Consequences

- Existing data classes are not rewritten; they follow this rule as they are touched.
- Systems exchange immutable events, which is what the network layer of 0004 serialises.
