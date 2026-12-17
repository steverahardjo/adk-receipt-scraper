package sjrah.saku.feature.expenses

import sjrah.saku.designsystem.components.SakuToastData
import sjrah.saku.designsystem.components.SakuToastDuration
import sjrah.saku.designsystem.components.SakuToastTone
import sjrah.saku.localization.ExpensesStrings
import sjrah.saku.localization.fill

/**
 * The one honest answer while the document picker is still a platform pass: name what could not be
 * attached instead of pretending a button works.
 */
internal fun pendingDocumentPickerToast(copy: ExpensesStrings, document: String): SakuToastData = SakuToastData(
    title = copy.pendingTitle,
    message = copy.pendingMessageTemplate.fill(document),
    tone = SakuToastTone.Neutral,
    duration = SakuToastDuration.Long,
)
