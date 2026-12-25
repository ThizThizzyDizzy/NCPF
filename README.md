# NCPF Library & Specifications
*For Legacy NCPF versions, see [NCPF Format and Configuration Guidelines](https://docs.google.com/document/d/1dzU2arDrD7n9doRua8laxzRy9_RtX-cuv1sUJBB5aGY/edit#heading=h.a5zsimflpf1b)*

This repository contains a basic library for encoding/decoding NCPF.JSON, using Gson.

The remainder of this README describes the NCPF format:

# File Format
NCPF is no longer just a file type, but rather a data structure, and can be saved in any file format that supports it.
Files should have a dual extension, with `.ncpf` followed by the extension of the format (For example, `.ncpf.json`)
Another prefix extension may be added as well to help denote the contents of the file; (ex. `.cfg.ncpf.json`) There is no defined naming convention for prefix extensions

Any file format that supports the neccesary data structure is supported.

# Primitive Types
- Object (Contains String-keyed elements in no particular order)
- Boolean
- String
- Integer (32 bit signed)
- Float (32 bit)
- List (An ordered list of elements, contains many items of one type)

# Complex Types
Commonly used types within NCPF that are standardized and defined here. They are all objects, containing the listed substructure

## Element
A part used in a design.
Elements have the following structure:
- **Object** `modules` (Optional; keyed list of additional modules)
- **String** `type`
- (additional values depending on the type, listed below)

Here is a list of all defined types:
- `legacy_block` (for 1.12 and below)
- `legacy_item` (for 1.12 and below)
- `legacy_fluid` (for 1.12 and below)
- `oredict` (for 1.12 and below; use tags for newer versions)
- `block` (1.13+)
- `item` (1.13+)
- `fluid` (1.13+)
- `block_tag`
- `item_tag`
- `fluid_tag`
- `list`
- `legacy_recipe` (For recipes without a unique identifier such as a namespaced key)
- `recipe` (For recipes with a unique identifier such as a namespaced key)

Custom types are also allowed.
It is highly reccommended to identify custom types to avoid compatibility issues (For example, using a namespaced key), but it is not required.

### Legacy Block
A block with optional metadata or NBT (1.12 and below)
- **String** `name` (Must be a namespaced key; ex. `minecraft:stone`)
- **Integer** `metadata` (must only be included if the block has multiple states)
- **Object** `blockstate` (optional, only include if a specific state or states are required)
This contains all required states, with the state name as the key, and the value as either an `Integer` or `String`
*Numerical values may not be saved as strings*
- **String** `nbt` (Optional; only for block entities. This is in SNBT format)

Due to 1.12's messy metadata/blockstate situation, both are present here. `blockstate` should contain all relevant states, including those defined by metadata

### Legacy Item
An item with optional metadata or NBT (1.12 and below)
- **String** `name`
- **Integer** `metadata` (must only be included if the item has variants)
- **String** `nbt` (Optional; This is in SNBT format)

### Legacy Fluid
A fluid (1.12 and below)
- **String** `name`

### Oredict
An collection of blocks or items defined by the oredict
- **String** `oredict`

### Block
A block with optional blockstates or NBT (1.13+)
- **String** `name` (Must be a namespaced key; ex. `minecraft:stone`)
- **Object** `blockstate` (optional, only include if a specific state or states are required)
This contains all required states, with the state name as the key, and the value as either an `Integer` or `String`
*Numerical values may not be saved as strings*
- **String** `nbt` (Optional; only for block entities.  This is in SNBT format)

### Item
An item with optional NBT (1.13+)
- **String** `name` (Must be a namespaced key; ex. `minecraft:stick`)
- **String** `nbt` (Optional; This is in SNBT format)

### Fluid
A fluid (1.13+)
- **String** `name` (Must be a namespaced key; ex. `minecraft:water`)

### Block Tag
A collection of blocks with optional blockstates or NBT (1.13+)
- **String** `name` (Must be a namespaced key, prefixed with `#`; ex. `#minecraft:fences`)
- **Object** `blockstate` (optional, only include if a specific state or states are required)
This contains all required states, with the state name as the key, and the value as either an `Integer` or `String`
*Numerical values may not be saved as strings*
- **String** `nbt` (Optional; only for block entities.  This is in SNBT format)

### Item Tag
A collection of items with optional NBT (1.13+)
- **String** `name` (Must be a namespaced key, prefixed with `#`; ex. `#minecraft:fences`)
- **String** `nbt` (Optional; This is in SNBT format)

### Fluid Tag
A collection of fluids (1.13+)
- **String** `name` (Must be a namespaced key, prefixed with `#`; ex. `#minecraft:water`)

### List
A collection of multiple allowed ingredients (ex. multiple oredicts) that may be used.
- **List** `elements` (List of Element Definitions, i.e. elements containing only a type and no data)

### Legacy Recipe
A recipe identified by its inputs and outputs.
- **Set** `inputs` (Ingredient stacks)
- **Set** `outputs` (Product stacks)

Each stack uses the fields of its element, with one additional field. For a `list` of alternatives, each child stack carries its own amount.
- **Integer** `amount` (The quantity for input or output. For fluids, this is in mb)

### Recipe
A recipe with a unique identifier.
- **String** `name` (The unique identifier for the recipe, usually a namespaced key)

## Module
Refers to a section of NCPF that may be added, extended, or replaced by addons or other software. These may be used to store additional information about configurations or designs that are not a part of core NCPF
It is reccommended to use a namespaced key to denote modules, but this is not required.

The following core modules are used in NCPF:

### Block Recipes
`ncpf:block_recipes`
Defines a list of recipes contained by a block (used for overhaul SFR and MSR, and may be used for custom configurations)
- **List** `recipes` (Optional; List of Elements)

### Machine Recipes
`ncpf:machine_recipes`

Declares recipes in the root or addon `modules` object. The same catalog can
describe machine processing and crafting across all design types.

- **Object** `machines` maps namespaced machine IDs to machine entries. IDs
  identify recipe categories, such as `minecraft:crafting`.
- Each machine entry contains a **List** `recipes` of `recipe` and
  `legacy_recipe` elements, and may contain an **Object** `modules` for
  machine metadata.

An addon may introduce new machine IDs or append recipes to an existing ID.
Consumers read root recipes first, then append addon recipes in addon order.
Recipe entries are retained in list order, including repeated entries. Machine
modules are combined by key, with later addons replacing earlier values for
the same key. The Machine Includes module defines its own merge behavior.

```json
{
  "modules": {
    "ncpf:machine_recipes": {
      "machines": {
        "minecraft:crafting": {
          "recipes": [
            {
              "type": "recipe",
              "name": "minecraft:stick",
              "modules": {
                "ncpf:recipe_processing": {
                  "inputs": [{"type": "item_tag", "name": "#minecraft:planks", "amount": 2}],
                  "outputs": [{"type": "item", "name": "minecraft:stick", "amount": 4}]
                }
              }
            }
          ]
        }
      }
    }
  }
}
```

### Machine Includes
`ncpf:machine_includes`

Use this module in a machine entry's `modules` object to reuse recipes
declared on other machines. For example, this entry in the `machines` map
uses all recipes from `minecraft:furnace` at half their original duration
and a fixed power draw of 20 RF/t.

```json
{
  "nuclearcraft:electric_furnace": {
    "recipes": [],
    "modules": {
      "ncpf:machine_includes": {
        "includes": [
          {"machine": "minecraft:furnace", "time_multiplier": 0.5, "power": 20}
        ]
      }
    }
  }
}
```

- **List** `includes` contains entries with a required **String** `machine`
  (the source machine ID) and optional **Float** `time`, `time_multiplier`,
  `power`, and `power_multiplier`.
- `time` and `power` set the effective duration in ticks and power draw in
  RF/t. Each absolute value takes precedence over its corresponding multiplier.
  A multiplier applies only when the inherited value is present.

Resolve includes after combining the root and addons. An addon can add a
source machine ID to the end of the include list or replace an include for
the same source ID at its original position. A machine's own recipes come
first, followed by the effective recipes from each include in order. Chained
includes apply overrides from the innermost include outward. Missing sources
and links back to a machine already on the current inclusion path contribute
no recipes. Include settings apply only to the imported recipes and are
preserved separately from the recipe definitions.

### Recipe Processing
`ncpf:recipe_processing`

Optional data in a recipe element's `modules` object.

- **Set** `inputs` and **Set** `outputs` (Optional inline stacks for a named
  `recipe`, using the same stack format as `legacy_recipe`.)
- **Float** `time` (Optional duration in game ticks. Use zero for instant crafting.)
- **Float** `power` (Optional energy consumed per tick, in RF/t. Use zero for
  unpowered recipes.)

A `legacy_recipe` carries its inputs and outputs on the element itself and can
use this module for time and power. A named recipe can be resolved by its ID
when inline stacks are omitted.

### Multipart Properties
`ncpf:multipart`

Declares ordered per-placement properties on a block element. Properties have no
inherent spatial meaning: their count, names, and order are defined by that block.
This does not describe multiple independently placed blocks inside a cell.

- **List** `properties` (Required, nonempty), each containing:
  - **String** `name` (Required, nonempty and unique within the block).
  - **List** `values` (Required, nonempty), each containing a unique nonempty
    **String** `name` and a primitive `value` to write to the game.
  - **Object** `mapping` (Required), describing the game destination:
    - `{"type":"blockstate","key":"property_name"}` writes a string,
      boolean, or 32-bit integer blockstate value. No `index` is allowed.
    - `{"type":"nbt_byte_array","key":"settings","index":0}` writes a
      signed byte (-128 through 127) into a root-level NBT byte-array field.
      All indices of that array must be covered, starting at zero with no gaps.

Mappings must not write the same destination twice. Unknown mapping types are retained during serialization but cannot be
resolved for placement. These are the only mapping types currently supported;
there is no general NBT path, filter, or microblock mechanism.

Example of a non-spatial block property:

```json
"ncpf:multipart": {
  "properties": [
    {
      "name": "mode",
      "values": [
        {"name": "off", "value": "inactive"},
        {"name": "on", "value": "active"}
      ],
      "mapping": {"type": "blockstate", "key": "mode"}
    }
  ]
}
```

For NuclearCraft tubes, a configuration can instead declare six properties with
four choices mapping to bytes 0, 1, 2, and 3 in the `settings` array. The property
order is arbitrary; each mapping explicitly specifies its byte-array index.
Directions are interpreted by the consuming application's tube support, not by NCPF.

### Multipart Design Selections

The four supported cuboidal design types (`nuclearcraft:underhaul_sfr`,
`nuclearcraft:overhaul_sfr`, `nuclearcraft:overhaul_msr`, and
`nuclearcraft:overhaul_turbine`) accept an optional **Array** `multipart`.

It is a conditional 3D array of selection lists (a Java `int[][][][]`):

1. Traverse the `design` array in X/Y/Z order.
2. Include only blocks declaring `ncpf:multipart`.
3. Omit rows without eligible blocks and planes without eligible rows, as with
   conditional recipe arrays. No coordinates or padding are stored.
4. Each remaining cell contains one choice index per declared property, in that
   block's `properties` order. Different blocks may have different property counts.

For a single eligible block with two properties selecting choices 1 and 0:

```json
"multipart": [[[[1, 0]]]]
```

`multipart` is required whenever the design contains eligible blocks. Every
eligible placement must have an explicit entry; there are no default selections.
Dimensions, property counts, and choice indices must match exactly; negative,
fractional, string, and out-of-range indices are invalid. Runtime compilation
emits complete entries when eligible blocks exist, and omits the field otherwise.

`RuntimeBlock.multipart` holds the per-placement selection list and must be non-null
for blocks declaring multipart properties. Runtime conversion and compilation copy selection arrays, independently
of shared block definitions. `MultipartModule.remap` converts selections between
definitions by property and choice names, rejecting missing properties or choices.
Never transfer indices directly between differently ordered definitions.

`RuntimeBlock.resolvePlacement()` returns a detached `block` or `legacy_block`
element with the selected game values applied. Mapped fields override base values;
unrelated blockstate and NBT fields remain intact. NBT byte arrays are emitted in
SNBT form, for example `{settings:[B;0b,1b,3b]}`. Root compound members are merged
while retaining nested SNBT values verbatim; the resolver is not a full SNBT parser
or game-version validator. Non-concrete elements cannot resolve multipart placement.
The returned element retains its modules, but its state and NBT are fully resolved.

Game importers must invoke this resolver (or implement equivalent documented
mapping behavior). This library change does not update any external game importer.
Existing files without multipart properties keep their old behavior.
Older consumers that do not implement this extension cannot reproduce these
placements; multipart-bearing designs must not be downgraded by discarding state.

# NCPF Structure
**NCPF Version 1**

## Base Structure
The base object contains the following tags:
- **Integer** `version` (The NCPF format version)
- **Object** `configuration` (This defines the indexing of elements used for designs in the file)
- **List** `addons` (Optional; a list of addons)
- **List** `designs` (Optional; A list of contained designs)
- **Object** `modules` (Contains various NCPF modules that can store additional information for the file)

## Configurations
The configuration object contains configurations for defined design types; keys are recommended to be namespaced keys, but this is not required.
The general configuration format is as follows:
- **Object** `modules` (Contains various NCPF modules that can store additional information for the configuration)

The following configurations are defined in NCPF:
`nuclearcraft:underhaul_sfr`
`nuclearcraft:overhaul_sfr`
`nuclearcraft:overhaul_msr`
`nuclearcraft:overhaul_turbine`

### Underhaul SFR
- **List** `blocks` (List of Elements)
- **List** `fuels` (List of Elements)
Block recipes (active coolers) may be defined by the `ncpf:block_recipes` module

### Overhaul SFR
- **List** `blocks` (List of Elements)
- **List** `coolant_recipes` (List of Elements)
Block recipes may be defined by the `ncpf:block_recipes` module

### Overhaul MSR
- **List** `blocks` (List of Elements)
Block recipes may be defined by the `ncpf:block_recipes` module

### Overhaul Turbine
- **List** `blocks` (List of Elements)
- **List** `recipes` (List of Elements)

## Addons
Addons can add configurations, or add elements or modules to any part of any configuration; They have the following structure:
- **Object** `modules` (keyed list of Modules)
- **Object** `configuration` (configurations added by this addon)

Elements in an addon must match the path of where they are to be added in the main configuration. Overriding elements is *not* allowed.
The resolution for conflicting modules depends on the specific module

## Designs
A design is a multiblock, structure, or other object described by this file; they have the following structure:
- **String** `type` (the type of the design. This must match the name of a configuration)
- **Object** `modules` (keyed list of Modules)
- **Array** `design` (An array containing a list of indicies that define the design; the structure of this array depends on the design type)
- (additional values depending on the type, listed below)

Element indicies start with the `configuration`, then continue through any matching elements in order of each addon in `addons`
(All indicies start at `0`)

The following types are defined in NCPF:
`nuclearcraft:underhaul_sfr`
`nuclearcraft:overhaul_sfr`
`nuclearcraft:overhaul_msr`
`nuclearcraft:overhaul_turbine`

Multi-dimensional arrays use nested arrays as the standard representation. For a 3D design, the structure is `design[x][y][z]`, including when an outer dimension has size one. For example, dimensions `[1,1,4]` use `[[[1,2,3,4]]]`, not `[1,2,3,4]`.

Recipe arrays also use nested arrays, grouped by X and Y, with only recipe-bearing blocks included.

The library accepts flattened arrays for compatibility with existing files, but flattened arrays are not the standard. When traversing either representation, Z changes fastest, followed by Y, then X:

```js
for(x=0; x<xSize; x++){
    for(y=0; y<ySize; y++){
        for(z=0; z<zSize; z++){
            // Process design[x][y][z].
        }
    }
}
```

### Underhaul SFR
- **Array** `dimensions` (An array of 3 Integers; The exterior XYZ dimensions)
- **Array** `design` (A 3D array of block indicies defining each block in the reactor. (`-1` for air))
- **Array** `block_recipes` (a 3D array of recipe indicies for each block in the reactor. These are in the same order as in `design`, but **Only the blocks that have recipes are included in this list** (`-1` for no recipe))
- **Integer** `fuel` (The index of the fuel used in the reactor)

### Overhaul SFR
- **Array** `dimensions` (An array of 3 Integers; The exterior XYZ dimensions)
- **Array** `design` (A 3D array of block indicies defining each block in the reactor. (`-1` for air))
- **Array** `block_recipes` (A 3D array of recipe indicies for each block in the reactor. These are in the same order as in `design`, but **Only the blocks that have recipes are included in this list** (`-1` for no recipe))
- **Integer** `coolant_recipe` (The index of the coolant recipe used in the reactor)

### Overhaul MSR
- **Array** `dimensions` (An array of 3 Integers; The exterior XYZ dimensions)
- **Array** `design` (A 3D array of block indicies defining each block in the reactor. (`-1` for air))
- **Array** `block_recipes` (A 3D array of recipe indicies for each block in the reactor. These are in the same order as in `design`, but **Only the blocks that have recipes are included in this list** (`-1` for no recipe))

### Overhaul Turbine
- **Array** `dimensions` (An array of 3 Integers; The exterior XYZ dimensions)
- **Array** `design` (A 3D array of block indicies defining each block in the turbine. (`-1` for air))
- **Integer** `recipe` (The index of the recipe used in the turbine)
