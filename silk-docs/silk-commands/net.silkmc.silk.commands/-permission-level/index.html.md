[silk-commands](../../index.html)/[net.silkmc.silk.commands](../index.html)/PermissionLevel

# PermissionLevel

enum [PermissionLevel](index.html) : [Enum](https://kotlinlang.org/api/latest/jvm/stdlib/kotlin-stdlib/kotlin/-enum/index.html)<[PermissionLevel](index.html)> ([source](https://github.com/SilkMC/silk/tree/main/silk-commands/src/main/kotlin/net/silkmc/silk/commands/PermissionLevel.kt#L7))

An enum containing known permission levels. Information taken from [the Minecraft wiki](https://minecraft.fandom.com/wiki/Permission_level#Java_Edition)

MembersEntries

## Entries

[NONE](-n-o-n-e/index.html)

Link copied to clipboard

[NONE](-n-o-n-e/index.html)

The default permission level.

[BYPASS\_SPAWN\_PROTECTION](-b-y-p-a-s-s_-s-p-a-w-n_-p-r-o-t-e-c-t-i-o-n/index.html)

Link copied to clipboard

[BYPASS\_SPAWN\_PROTECTION](-b-y-p-a-s-s_-s-p-a-w-n_-p-r-o-t-e-c-t-i-o-n/index.html)

Players with this level can bypass spawn protection.

[COMMAND\_RIGHTS](-c-o-m-m-a-n-d_-r-i-g-h-t-s/index.html)

Link copied to clipboard

[COMMAND\_RIGHTS](-c-o-m-m-a-n-d_-r-i-g-h-t-s/index.html)

This level allows player to use all commands, except the ones managing other players, such as `/ban` and `/kick`.

[BAN\_RIGHTS](-b-a-n_-r-i-g-h-t-s/index.html)

Link copied to clipboard

[BAN\_RIGHTS](-b-a-n_-r-i-g-h-t-s/index.html)

All previous rights plus the right to ban and kick players.

[OWNER](-o-w-n-e-r/index.html)

Link copied to clipboard

[OWNER](-o-w-n-e-r/index.html)

All previous rights plus the ability to stop the server.

## Properties

[entries](entries.html)

Link copied to clipboard

val [entries](entries.html): [EnumEntries](https://kotlinlang.org/api/latest/jvm/stdlib/kotlin-stdlib/kotlin.enums/-enum-entries/index.html)<[PermissionLevel](index.html)>

Returns a representation of an immutable list of all enum entries, in the order they're declared.

[level](level.html)

Link copied to clipboard

val [level](level.html): [Int](https://kotlinlang.org/api/latest/jvm/stdlib/kotlin-stdlib/kotlin/-int/index.html)

[name](-o-w-n-e-r/index.html#-372974862%2FProperties%2F-179987238)

Link copied to clipboard

val [name](-o-w-n-e-r/index.html#-372974862%2FProperties%2F-179987238): [String](https://kotlinlang.org/api/latest/jvm/stdlib/kotlin-stdlib/kotlin/-string/index.html)

[ordinal](-o-w-n-e-r/index.html#-739389684%2FProperties%2F-179987238)

Link copied to clipboard

val [ordinal](-o-w-n-e-r/index.html#-739389684%2FProperties%2F-179987238): [Int](https://kotlinlang.org/api/latest/jvm/stdlib/kotlin-stdlib/kotlin/-int/index.html)

## Functions

[valueOf](value-of.html)

Link copied to clipboard

fun [valueOf](value-of.html)(value: [String](https://kotlinlang.org/api/latest/jvm/stdlib/kotlin-stdlib/kotlin/-string/index.html)): [PermissionLevel](index.html)

Returns the enum constant of this type with the specified name. The string must match exactly an identifier used to declare an enum constant in this type. (Extraneous whitespace characters are not permitted.)

[values](values.html)

Link copied to clipboard

fun [values](values.html)(): [Array](https://kotlinlang.org/api/latest/jvm/stdlib/kotlin-stdlib/kotlin/-array/index.html)<[PermissionLevel](index.html)>

Returns an array containing the constants of this enum type, in the order they're declared.