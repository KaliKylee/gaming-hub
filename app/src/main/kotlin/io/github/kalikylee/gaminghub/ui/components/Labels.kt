package io.github.kalikylee.gaminghub.ui.components

import androidx.annotation.StringRes
import io.github.kalikylee.gaminghub.R
import io.github.kalikylee.gaminghub.domain.library.SortOrder
import io.github.kalikylee.gaminghub.domain.model.PortClassification

@StringRes
fun PortClassification.labelRes(): Int = when (this) {
    PortClassification.OFFICIAL_PORT -> R.string.class_official
    PortClassification.UNOFFICIAL_PORT -> R.string.class_unofficial
    PortClassification.UNVERIFIED -> R.string.class_unverified
}

@StringRes
fun SortOrder.labelRes(): Int = when (this) {
    SortOrder.NAME_ASC -> R.string.sort_name_asc
    SortOrder.NAME_DESC -> R.string.sort_name_desc
    SortOrder.RECENTLY_ADDED -> R.string.sort_recent
}
