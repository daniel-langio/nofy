# 0002. Scene, character and network formats stay compatible

Date: 2026-12-20. Status: Accepted.

## Context

Scenes, entities, rigs, poses and clips are JSON under `assets/data/`, and exported character art is committed. Game content (worlds, resources, rules) is authored against these formats, and online peers must agree on the network messages.

## Decision

- A field of an existing JSON format is never renamed or removed. A new field has a default that keeps the old files valid.
- A format that changes incompatibly gets a new file or a `version` field; the old one is migrated once, by a tool.
- Network messages carry a protocol version. A peer with another version is refused with a specific error.

## Consequences

- Existing scenes and the cast keep loading when the engine grows.
- A breaking change is visible as a new record that replaces this one for that format.
