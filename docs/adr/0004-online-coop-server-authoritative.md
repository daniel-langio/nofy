# 0004. Online co-op runs one authoritative simulation

Date: 2026-12-20. Status: Accepted.

## Context

The game is cooperative and played online. Interactive NPCs and cutscenes must look the same for every player, and a cutscene must not be started twice.

## Decision

- One host owns the `GameWorld`. Clients send player commands (input intents); the host applies them, advances the world at a fixed timestep and sends the resulting state and events.
- The simulation is a function of world state and commands, with no wall-clock or unseeded randomness, so a cutscene is the same sequence of steps for everyone.
- `core` holds the simulation and the protocol as plain Java with a transport port (`Transport`); the libGDX/Netty adapter lives in `lwjgl3`. The simulation runs headless in tests with a local transport.
- Cutscenes are data (JSON steps) started by an event on the host and played by every client from the host's start tick.

## Consequences

- Single-player is the host and one local client.
- Rendering, input and audio are client-side and never change world state directly.
- The HTML (GWT) module may join as a client later through another transport adapter.
