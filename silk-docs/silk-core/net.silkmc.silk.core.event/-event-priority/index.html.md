[silk-core](../../index.html)/[net.silkmc.silk.core.event](../index.html)/EventPriority

# EventPriority

enum [EventPriority](index.html) : [Enum](https://kotlinlang.org/api/latest/jvm/stdlib/kotlin-stdlib/kotlin/-enum/index.html)<[EventPriority](index.html)> ([source](https://github.com/SilkMC/silk/tree/main/silk-core/src/main/kotlin/net/silkmc/silk/core/event/EventPriority.kt#L9))

Enum constants representing a priority which an event listener may have over other event listeners. The priority goes from [FIRST](-f-i-r-s-t/index.html) (executed before everything else) to [LAST](-l-a-s-t/index.html) (executed after everything else has finished).

MembersEntries

## Entries

[FIRST](-f-i-r-s-t/index.html)

Link copied to clipboard

[FIRST](-f-i-r-s-t/index.html)

[EARLY](-e-a-r-l-y/index.html)

Link copied to clipboard

[EARLY](-e-a-r-l-y/index.html)

[NORMAL](-n-o-r-m-a-l/index.html)

Link copied to clipboard

[NORMAL](-n-o-r-m-a-l/index.html)

[LATE](-l-a-t-e/index.html)

Link copied to clipboard

[LATE](-l-a-t-e/index.html)

[LAST](-l-a-s-t/index.html)

Link copied to clipboard

[LAST](-l-a-s-t/index.html)

## Properties

[entries](entries.html)

Link copied to clipboard

val [entries](entries.html): [EnumEntries](https://kotlinlang.org/api/latest/jvm/stdlib/kotlin-stdlib/kotlin.enums/-enum-entries/index.html)<[EventPriority](index.html)>

Returns a representation of an immutable list of all enum entries, in the order they're declared.

[name](-l-a-s-t/index.html#-372974862%2FProperties%2F1209998627)

Link copied to clipboard

val [name](-l-a-s-t/index.html#-372974862%2FProperties%2F1209998627): [String](https://kotlinlang.org/api/latest/jvm/stdlib/kotlin-stdlib/kotlin/-string/index.html)

[ordinal](-l-a-s-t/index.html#-739389684%2FProperties%2F1209998627)

Link copied to clipboard

val [ordinal](-l-a-s-t/index.html#-739389684%2FProperties%2F1209998627): [Int](https://kotlinlang.org/api/latest/jvm/stdlib/kotlin-stdlib/kotlin/-int/index.html)

## Functions

[valueOf](value-of.html)

Link copied to clipboard

fun [valueOf](value-of.html)(value: [String](https://kotlinlang.org/api/latest/jvm/stdlib/kotlin-stdlib/kotlin/-string/index.html)): [EventPriority](index.html)

Returns the enum constant of this type with the specified name. The string must match exactly an identifier used to declare an enum constant in this type. (Extraneous whitespace characters are not permitted.)

[values](values.html)

Link copied to clipboard

fun [values](values.html)(): [Array](https://kotlinlang.org/api/latest/jvm/stdlib/kotlin-stdlib/kotlin/-array/index.html)<[EventPriority](index.html)>

Returns an array containing the constants of this enum type, in the order they're declared.