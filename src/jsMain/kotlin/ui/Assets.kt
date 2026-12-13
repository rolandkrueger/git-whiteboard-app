package ui

// Self-contained styling and icons: Bulma CSS is inlined by webpack, Font Awesome is a subset
// library rendered as inline SVG. Nothing is loaded from a CDN.

@JsModule("bulma/css/bulma.min.css")
@JsNonModule
external object BulmaCss

@JsModule("@fortawesome/fontawesome-svg-core")
@JsNonModule
external object FontAwesomeCore {
    val library: dynamic
    val dom: dynamic
}

private val solidIcons: List<dynamic> = listOf(
    js("require('@fortawesome/free-solid-svg-icons/faLevelDownAlt')").faLevelDownAlt,
    js("require('@fortawesome/free-solid-svg-icons/faTrash')").faTrash,
    js("require('@fortawesome/free-solid-svg-icons/faUndo')").faUndo,
    js("require('@fortawesome/free-solid-svg-icons/faRedo')").faRedo,
    js("require('@fortawesome/free-solid-svg-icons/faTag')").faTag,
    js("require('@fortawesome/free-solid-svg-icons/faSyncAlt')").faSyncAlt,
    js("require('@fortawesome/free-solid-svg-icons/faStar')").faStar,
    js("require('@fortawesome/free-solid-svg-icons/faShare')").faShare,
    js("require('@fortawesome/free-solid-svg-icons/faSave')").faSave,
    js("require('@fortawesome/free-solid-svg-icons/faPlusCircle')").faPlusCircle,
    js("require('@fortawesome/free-solid-svg-icons/faPlus')").faPlus,
    js("require('@fortawesome/free-solid-svg-icons/faListOl')").faListOl,
    js("require('@fortawesome/free-solid-svg-icons/faHourglassEnd')").faHourglassEnd,
    js("require('@fortawesome/free-solid-svg-icons/faGamepad')").faGamepad,
    js("require('@fortawesome/free-solid-svg-icons/faExclamationTriangle')").faExclamationTriangle,
    js("require('@fortawesome/free-solid-svg-icons/faEraser')").faEraser,
    js("require('@fortawesome/free-solid-svg-icons/faCompressAlt')").faCompressAlt,
    js("require('@fortawesome/free-solid-svg-icons/faCodeBranch')").faCodeBranch,
    js("require('@fortawesome/free-solid-svg-icons/faCloudUploadAlt')").faCloudUploadAlt,
    js("require('@fortawesome/free-solid-svg-icons/faCloudDownloadAlt')").faCloudDownloadAlt,
    js("require('@fortawesome/free-solid-svg-icons/faClone')").faClone,
    js("require('@fortawesome/free-solid-svg-icons/faBroom')").faBroom,
    js("require('@fortawesome/free-solid-svg-icons/faBandAid')").faBandAid,
    js("require('@fortawesome/free-solid-svg-icons/faAngleDoubleDown')").faAngleDoubleDown,
    js("require('@fortawesome/free-solid-svg-icons/faChevronRight')").faChevronRight,
    js("require('@fortawesome/free-solid-svg-icons/faChevronLeft')").faChevronLeft,
    js("require('@fortawesome/free-solid-svg-icons/faArrowUp')").faArrowUp,
    js("require('@fortawesome/free-solid-svg-icons/faArrowDown')").faArrowDown,
)

/** Registers the bundled styles and icon library and keeps `<i class="fa-*">` elements replaced by SVGs. */
fun installAssets() {
    check(BulmaCss != null) { "Bulma CSS missing" }
    val library = FontAwesomeCore.library
    solidIcons.forEach { library.add(it) }
    library.add(js("require('@fortawesome/free-regular-svg-icons/faHandLizard')").faHandLizard)
    // watch() also covers icons inserted later (rebase plan dialog arrows)
    FontAwesomeCore.dom.watch()
}
