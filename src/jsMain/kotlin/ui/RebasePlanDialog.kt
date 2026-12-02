package ui

import graph.RebaseAction
import graph.RebasePlan
import graph.RebasePlanEntry
import kotlinx.browser.document
import org.w3c.dom.HTMLElement
import org.w3c.dom.HTMLSelectElement

/** Modal plan editor for `rebase -i HEAD~n`: one row per commit (oldest first) with action select and up/down buttons. */
object RebasePlanDialog {
    fun show(n: Int, commitIds: List<String>, onStart: (List<RebasePlanEntry>) -> Unit) {
        val entries = commitIds.map { RebasePlanEntry(it, RebaseAction.PICK) }.toMutableList()

        val modal = document.createElement("div") as HTMLElement
        modal.id = "rebasePlanDialog"
        modal.classList.add("modal", "is-active")
        val background = document.createElement("div") as HTMLElement
        background.classList.add("modal-background")
        val card = document.createElement("div") as HTMLElement
        card.classList.add("modal-card")

        val head = document.createElement("header") as HTMLElement
        head.classList.add("modal-card-head")
        val title = document.createElement("p") as HTMLElement
        title.classList.add("modal-card-title")
        title.textContent = "Interactive rebase: HEAD~$n"
        head.appendChild(title)

        val body = document.createElement("section") as HTMLElement
        body.classList.add("modal-card-body")
        val hint = document.createElement("p") as HTMLElement
        hint.classList.add("help", "mb-3")
        hint.textContent = "Oldest commit first, like Git's todo list. Commits are applied top to bottom."
        val rows = document.createElement("div") as HTMLElement
        rows.id = "rebasePlanRows"
        val error = document.createElement("p") as HTMLElement
        error.id = "rebasePlanError"
        error.classList.add("help", "is-danger")
        body.appendChild(hint)
        body.appendChild(rows)
        body.appendChild(error)

        val foot = document.createElement("footer") as HTMLElement
        foot.classList.add("modal-card-foot")
        val start = document.createElement("button") as HTMLElement
        start.id = "rebasePlanStartButton"
        start.classList.add("button", "is-success")
        start.textContent = "Start rebase"
        val cancel = document.createElement("button") as HTMLElement
        cancel.id = "rebasePlanCancelButton"
        cancel.classList.add("button")
        cancel.textContent = "Cancel"
        foot.appendChild(start)
        foot.appendChild(cancel)

        card.appendChild(head)
        card.appendChild(body)
        card.appendChild(foot)
        modal.appendChild(background)
        modal.appendChild(card)

        fun close() { document.body?.removeChild(modal) }

        fun move(i: Int, delta: Int, render: () -> Unit) {
            val j = i + delta
            if (j < 0 || j >= entries.size) return
            val tmp = entries[i]
            entries[i] = entries[j]
            entries[j] = tmp
            render()
        }

        fun render() {
            rows.textContent = ""
            error.textContent = ""
            entries.forEachIndexed { i, entry ->
                val row = document.createElement("div") as HTMLElement
                row.classList.add("field", "has-addons", "rebase-plan-row")
                row.setAttribute("data-commit", entry.commitId)

                val select = document.createElement("select") as HTMLSelectElement
                RebaseAction.values().forEach { a ->
                    val option = document.createElement("option") as org.w3c.dom.HTMLOptionElement
                    option.value = a.label
                    option.textContent = a.label
                    option.selected = a == entry.action
                    select.appendChild(option)
                }
                select.onchange = {
                    entries[i] = RebasePlanEntry(entry.commitId, RebaseAction.values().first { it.label == select.value })
                    error.textContent = ""
                    null
                }
                val selectWrap = document.createElement("div") as HTMLElement
                selectWrap.classList.add("select")
                selectWrap.appendChild(select)
                val selectControl = document.createElement("div") as HTMLElement
                selectControl.classList.add("control")
                selectControl.appendChild(selectWrap)

                val idControl = document.createElement("div") as HTMLElement
                idControl.classList.add("control", "is-expanded")
                val idText = document.createElement("span") as HTMLElement
                idText.classList.add("button", "is-static", "is-fullwidth", "is-justify-content-flex-start")
                idText.textContent = entry.commitId
                idControl.appendChild(idText)

                fun arrow(label: String, icon: String, delta: Int): HTMLElement {
                    val control = document.createElement("div") as HTMLElement
                    control.classList.add("control")
                    val button = document.createElement("button") as HTMLElement
                    button.classList.add("button", label)
                    val span = document.createElement("span") as HTMLElement
                    span.classList.add("icon")
                    val ic = document.createElement("i") as HTMLElement
                    ic.classList.add("fas", icon)
                    span.appendChild(ic)
                    button.appendChild(span)
                    button.onclick = { move(i, delta, ::render); null }
                    control.appendChild(button)
                    return control
                }

                row.appendChild(idControl)
                row.appendChild(selectControl)
                row.appendChild(arrow("rebase-plan-up", "fa-arrow-up", -1))
                row.appendChild(arrow("rebase-plan-down", "fa-arrow-down", 1))
                rows.appendChild(row)
            }
        }

        start.onclick = {
            val problem = RebasePlan.problem(entries)
            if (problem != null) {
                error.textContent = problem
            } else {
                val plan = entries.toList()
                close()
                onStart(plan)
            }
            null
        }
        cancel.onclick = { close(); null }
        background.onclick = { close(); null }

        render()
        document.body?.appendChild(modal)
    }
}
