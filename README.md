# Scaffolding Blueprint

Scaffolding Blueprint lets you copy, retract, preview, and rebuild connected
scaffolding structures while preserving their shape relative to the player.

## Requirements

- Minecraft 1.21.1
- Fabric Loader and Fabric API, or NeoForge
- Architectury API
- Java 21

## Controls

- Craft an empty blueprint with scaffolding in the center, redstone below it,
  and paper in the other seven crafting-grid slots.
- Empty blueprint + right-click scaffolding: copy the connected structure.
- Empty blueprint + shift-right-click scaffolding: retract the structure.
- Filled blueprint + right-click a block: set or move the placement preview.
- Filled blueprint + right-click air: cancel the preview.
- Filled blueprint + shift-right-click: place the active preview, or place
  directly at the clicked block when no preview is active.
- Craft a filled blueprint by itself: clear its saved structure.

## Configuration

The shared config is generated at `config/scaffoldblueprint.properties`.

- `max_scaffolding_blocks=128`
- `consume_blueprint_after_placing=true`: empty the blueprint after successful
  placement in survival mode. Set it to `false` to keep the filled blueprint
  reusable. Creative players always keep filled blueprints.

## Building

Scaffolding Blueprint requires Java 21. Clone the repository and run:

```shell
./gradlew build
```

On Windows, use `gradlew.bat build`. Release jars are generated in
`fabric/build/libs` and `neoforge/build/libs`.

## License

Scaffolding Blueprint is licensed under GNU GPL version 3 only.
