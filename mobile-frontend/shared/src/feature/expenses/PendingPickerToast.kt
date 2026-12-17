package sjrah.saku.feature.expenses

import sjrah.saku.designsystem.components.SakuToastData
import sjrah.saku.designsystem.components.SakuToastDuration
import sjrah.saku.designsystem.components.SakuToastTone

/**
 * The one honest answer while the document picker is still a platform pass: name what could not be
 * attached instead of pretending a button works.
 */
internal fun pendingDocumentPickerToast(document: String): SakuToastData = SakuToastData(
    title = "Not wired yet",
    message = "Attaching $document needs the document picker.",
    tone = SakuToastTone.Neutral,
    duration = SakuToastDuration.Long,
)
