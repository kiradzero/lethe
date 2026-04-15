- [[Моды]]
- # Mod Concept: Magical Language, Spell Nodes, and Territorial Expansion
- ## Core Idea of the Mod
  - The mod is built around the concept of a **magical language** that the player gradually learns through world exploration.
  - This language is used not only for atmosphere, but as a **tool for constructing magic**.
  - The player:
    - finds scrolls and artifacts
    - deciphers words
    - learns grammar
    - assembles spells
    - connects them to items and territories
  - builds magic supply infrastructure
  - Core fantasy:
    - > Magic is a programmable system of rules written in an ancient language.

---

- ## Core Gameplay Loop
  - World exploration
  - Searching for words and language fragments
  - Partial translation of text
  - Unlocking grammar
  - Spell assembly
  - Connecting them to items or territories
  - Creating mana infrastructure
  - Expanding capabilities

---

- ## Spell Architecture: Node System
  - A spell is a **construction of nodes**, not a single fixed effect.
  - Each node performs a specific role.
  - ### Main Node Categories
    - #### Trigger
      - When it activates.
      - Examples:
        - hold
        - use
        - attack
        - kill
        - shoot
        - hit_entity
        - hit_block
        - enter_area
        - stay
        - tick
    ***
    - #### Condition
      - Under what circumstances.
      - Examples:
        - if target is an enemy
        - if it is night
        - if health is below 50%
        - if the player is underwater
        - if the item is present
    ***
    - #### Effect
      - What happens.
      - Examples:
        - damage
        - slow
        - ignite
        - shield
        - teleport
        - summon
        - block transformation
        - mana restoration
    ***
    - #### Target
      - What it affects.
      - Examples:
        - self
        - entity
        - projectile
        - block
        - area
      ***
    - #### Termination
      - When the effect ends.
      - Examples:
        - once
        - while holding the item
        - while inside the territory
        - until the resource is depleted

---

- ## Connecting Spells to Objects
  - Objects provide **input nodes**.
  - The player connects constructions to them.
  ***
  - ### Example: sword
    - Available triggers:
      - hold
      - attack
      - kill
    - Example configuration:
      - attack → fire damage
      - kill → mana restore
      - hold → defense aura

---

- ## Mana System
  - Multiple resource types are used (instead of a single mana resource, different resources come from different sources).
  - This prevents monotonous farming.

---

- ## Mana Consumption
  - Different actions use different resources.

---

- ## Mana Restoration
  - Restoration is a standard effect.
  ***
  - ### Types of Restoration
    - #### Instant
      - consume item → mana
    - #### Gradual
      - consume fuel → regen mana
    - #### Conditional
      - on kill → mana
    - #### Infrastructure
      - structure → mana

---

- ## Built-in Spell Power Supply
  - A construction can sustain itself.
  ***
  - ### Example
    - shield:
      - cost: 3 mana/tick
    - supply:
      - consume item
        → +4 mana/tick
    ***
    - Result:
      - the shield operates as long as resources are available.

---

- ## Balance Constraints
  - To prevent infinite loops
  ***
  - ### Losses
    - conversion efficiency < 100%
  ***
  - ### Rate Limiting
    - max items per second
  ***
  - ### Delay
    - mana appears later
  ***
- ## Spell Complexity System
  - Complexity is determined not only by power.
  ***
  - Factors:
    - number of nodes
    - number of effects
    - number of mana types
    - number of active objects
  ***
- ## Partial Translation
  - Example:
    - "len sor finto mali nama te"
    - The player knows:
      - len = fire
      - te = self
      - Display:
        - Fire [???] [???] [???] [???] Self

---

- ## Final Mod Definition
  - This is a mod about a magical language in which the player:
  - explores the world
  - learns words
  - builds spells
  - connects them to items
  - gathers resources
  - automates magic
  - expands their control over the world
  - Magic becomes not a set of effects, but:
    - a system for programming reality.
