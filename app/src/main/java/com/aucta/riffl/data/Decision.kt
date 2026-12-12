package com.aucta.riffl.data

/** The three sorting decisions, as in the web app. */
enum class Decision {
    KEEP,

    /** Shown as "Archive" in the mobile UI: the file is set aside in `riffl/skip/`. */
    SKIP,

    /** Deferred deletion: the file waits in `riffl/delete/` for the user to remove it. */
    DELETE,
    ;

    /** Folder under `riffl/` that holds the files sorted this way. */
    val folderName: String get() = name.lowercase()
}
