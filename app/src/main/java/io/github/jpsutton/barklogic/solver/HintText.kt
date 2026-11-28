package io.github.jpsutton.barklogic.solver

/** One-sentence reasons for hints, in plain words. Rows and columns are numbered from 1. */
object HintText {
    fun reason(hint: Hint): String = when (hint) {
        is Hint.Dog -> reason(hint.deduction)
        is Hint.NoDog -> reason(hint.deduction)
        is Hint.MarksContradict -> "Some of your X marks are on cells where a dog belongs. Undo marks to continue."
        Hint.None -> ""
    }

    fun reason(d: Deduction): String {
        val g = d.groups
        return when (d.technique) {
            Technique.SINGLE ->
                "${cap(name(g[0]))} has only one open cell left, so the dog goes there."
            Technique.REGION_IN_LINE ->
                "${cap(name(g[0]))} can only use cells in ${name(g[1])}, so no other region can have a dog in ${name(g[1])}."
            Technique.LINE_IN_REGION ->
                "${cap(name(g[0]))} can only be filled from ${name(g[1])}, so that region has no dog outside ${name(g[0])}."
            Technique.SUBSET2, Technique.SUBSET3 -> {
                val k = g.size / 2
                val first = g.take(k)
                val second = g.drop(k)
                val count = if (k == 2) "two" else "three"
                if (first[0].kind == GroupKind.REGION) {
                    "These $count regions fit only in ${list(second)}, so no other region can have a dog there."
                } else {
                    "${cap(list(first))} can only be filled from these $count regions, so those regions have no dog elsewhere."
                }
            }
            Technique.CONTRADICTION ->
                "A dog here would leave ${name(g[0])} with nowhere for its dog."
            Technique.CONTRADICTION_SINGLES ->
                "A dog here would force other dogs, and then ${name(g[0])} would have nowhere for its dog."
        }
    }

    private fun name(group: Group): String = when (group.kind) {
        GroupKind.ROW -> "row ${group.index + 1}"
        GroupKind.COLUMN -> "column ${group.index + 1}"
        GroupKind.REGION -> "the highlighted region"
    }

    /** "rows 2 and 5", "columns 1, 3 and 4" for lines of one kind; "these regions" are never listed. */
    private fun list(lines: List<Group>): String {
        val word = if (lines[0].kind == GroupKind.ROW) "rows" else "columns"
        val numbers = lines.map { (it.index + 1).toString() }
        val joined = if (numbers.size == 1) numbers[0] else numbers.dropLast(1).joinToString(", ") + " and " + numbers.last()
        return "$word $joined"
    }

    private fun cap(s: String) = s.replaceFirstChar { it.uppercase() }
}
