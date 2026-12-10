package sjrah.saku.feature.funds

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.launch
import sjrah.saku.designsystem.SakuIcons
import sjrah.saku.designsystem.SakuShapes
import sjrah.saku.designsystem.SakuTheme
import sjrah.saku.designsystem.components.BodyLevel
import sjrah.saku.designsystem.components.LabelLevel
import sjrah.saku.designsystem.components.LocalSakuToast
import sjrah.saku.designsystem.components.MonoLevel
import sjrah.saku.designsystem.components.SakuBody
import sjrah.saku.designsystem.components.SakuButton
import sjrah.saku.designsystem.components.SakuChip
import sjrah.saku.designsystem.components.SakuChipVariant
import sjrah.saku.designsystem.components.SakuFloatingHeader
import sjrah.saku.designsystem.components.SakuHeaderAction
import sjrah.saku.designsystem.components.SakuLabel
import sjrah.saku.designsystem.components.SakuMono
import sjrah.saku.designsystem.components.SakuSegment
import sjrah.saku.designsystem.components.SakuSegmentedControl
import sjrah.saku.designsystem.components.SakuSwitch
import sjrah.saku.designsystem.components.SakuTextField
import sjrah.saku.designsystem.components.SakuTitle
import sjrah.saku.designsystem.components.SakuToastData
import sjrah.saku.designsystem.components.SakuToastTone
import sjrah.saku.designsystem.components.TitleLevel
import sjrah.saku.domain.Asset
import sjrah.saku.domain.AssetKind
import sjrah.saku.domain.HoldingTag
import sjrah.saku.domain.Liquidity
import sjrah.saku.domain.PortfolioSnapshot
import sjrah.saku.domain.formatMask
import sjrah.saku.domain.parseUsdToCents
import sjrah.saku.nfc.NFC_SCAN_WINDOW_MILLIS
import sjrah.saku.nfc.NfcScan
import sjrah.saku.nfc.NfcScanner
import sjrah.saku.nfc.NfcStatus
import sjrah.saku.nfc.rememberNfcScanner

/** How a holding gets into the vault: typed, or read off a tag that is already labelled. */
enum class AddAssetMode { Form, Tag }

/**
 * Add one holding to a lane, either by typing it or by tapping the tag stuck to it.
 *
 * The tag path deliberately does not save anything: a tag knows the card's name and its last four
 * digits, and it cannot know the balance, because whatever number was burned into the sticker is
 * wrong by now. So a scan fills the form and the person types the one figure only they know — the
 * button that commits is the same button in both modes.
 *
 * @param liquidity the lane being added to; it decides which kinds are on offer and where the row
 *   lands when it is saved.
 * @param portfolio the vault as it stands, asked for one thing: a free id for the new holding.
 * @param initialMode opens on the tag panel instead of the form — the screenshot harness uses it.
 * @param initialPayload applies a tag payload on first composition, so a capture can show the
 *   prefilled state without driving a scan.
 */
@Composable
fun AddAssetScreen(
    liquidity: Liquidity,
    portfolio: PortfolioSnapshot,
    onBack: () -> Unit,
    onSave: (Asset) -> Unit,
    modifier: Modifier = Modifier,
    initialMode: AddAssetMode = AddAssetMode.Form,
    initialPayload: String? = null,
) {
    val colors = SakuTheme.colors
    val spacing = SakuTheme.spacing
    val toast = LocalSakuToast.current
    val scanner = rememberNfcScanner()
    val kinds = AssetKind.entries.filter { it.liquidity == liquidity }

    var mode by remember { mutableStateOf(initialMode) }
    // A capture can arrive holding a tag rather than waiting for one; the state starts there so the
    // screen never composes empty and then jumps.
    val prefilled = remember(initialPayload) { initialPayload?.let(HoldingTag::parse) }
    var kind by remember {
        mutableStateOf(
            prefilled?.kind?.takeIf { it.liquidity == liquidity } ?: kinds.first(),
        )
    }
    var name by remember { mutableStateOf(prefilled?.name.orEmpty()) }
    var institution by remember { mutableStateOf(prefilled?.institution.orEmpty()) }
    var mask by remember { mutableStateOf(prefilled?.mask.orEmpty().filter(Char::isDigit).takeLast(4)) }
    var amount by remember { mutableStateOf("") }
    var owed by remember { mutableStateOf(kind == AssetKind.Credit) }

    /** Fill the form from a tag; false when this tag is not a holding for this lane. */
    fun applyTag(payload: String): TagHandling {
        val tag = HoldingTag.parse(payload) ?: return TagHandling.NoDetails
        val tagged = tag.kind
        if (tagged != null && tagged.liquidity != liquidity) return TagHandling.WrongLane(tagged)
        name = tag.name
        institution = tag.institution
        mask = tag.mask.filter { it.isDigit() }.takeLast(4)
        if (tagged != null) {
            kind = tagged
            owed = tagged == AssetKind.Credit
        }
        return TagHandling.Applied
    }

    val cents = parseUsdToCents(amount)
    val canSave = name.isNotBlank() && cents != null && cents > 0

    fun save() {
        val magnitude = parseUsdToCents(amount) ?: return
        val signed = if (kind == AssetKind.Credit && owed) -magnitude else magnitude
        onSave(
            Asset(
                id = portfolio.nextId(name.trim()),
                kind = kind,
                name = name.trim(),
                institution = institution.trim(),
                mask = formatMask(mask),
                amountCents = signed,
                deltaLabel = if (signed < 0) "Owed" else "",
                deltaPositive = signed >= 0,
            ),
        )
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(colors.surface),
    ) {
        SakuFloatingHeader(
            title = "Add holding",
            subtitle = "${liquidity.label} · ${kinds.size} kinds",
            onBack = onBack,
            modifier = Modifier.padding(horizontal = spacing.pageMargin, vertical = spacing.sm),
            actions = {
                SakuHeaderAction(
                    icon = SakuIcons.Nfc,
                    contentDescription = "Read a holding tag",
                    onClick = { mode = AddAssetMode.Tag },
                    highlighted = mode == AddAssetMode.Tag,
                )
            },
        )

        Column(
            modifier = Modifier
                .weight(1f)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = spacing.pageMargin)
                .padding(top = spacing.lg, bottom = spacing.xl),
            verticalArrangement = Arrangement.spacedBy(spacing.section),
        ) {
            SakuSegmentedControl(
                segments = AddAssetModes,
                selectedIndex = mode.ordinal,
                onSelect = { mode = AddAssetMode.entries[it] },
            )

            when (mode) {
                AddAssetMode.Form -> {
                    Column(verticalArrangement = Arrangement.spacedBy(spacing.lg)) {
                        KindPicker(
                            kinds = kinds,
                            selected = kind,
                            onSelect = { picked ->
                                kind = picked
                                owed = picked == AssetKind.Credit
                            },
                        )
                        SakuTextField(
                            value = name,
                            onValueChange = { name = it },
                            label = "Name",
                            placeholder = kind.namePlaceholder(),
                        )
                        SakuTextField(
                            value = institution,
                            onValueChange = { institution = it },
                            label = "Institution or detail",
                            placeholder = kind.institutionPlaceholder(),
                        )
                        if (kind.hasAccountNumber) {
                            SakuTextField(
                                value = mask,
                                onValueChange = { mask = it.filter(Char::isDigit).take(4) },
                                label = "Last four digits",
                                placeholder = "4821",
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            )
                        }
                        SakuTextField(
                            value = amount,
                            onValueChange = { amount = sanitizeAmount(it) },
                            label = if (kind == AssetKind.Credit) "Statement balance" else "Current value",
                            placeholder = "0.00",
                            prefix = "$",
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        )
                        if (kind == AssetKind.Credit) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(spacing.sm),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    SakuLabel(
                                        text = "I owe this amount",
                                        level = LabelLevel.Medium,
                                        color = colors.onSurface,
                                    )
                                    SakuMono(
                                        text = "Held as a negative figure, so liquid stays net of debt",
                                        level = MonoLevel.Small,
                                        color = colors.onSurfaceVariant,
                                        maxLines = 2,
                                    )
                                }
                                SakuSwitch(checked = owed, onCheckedChange = { owed = it })
                            }
                        }
                        SakuButton(
                            text = "Add to ${liquidity.label.lowercase()}",
                            onClick = ::save,
                            enabled = canSave,
                            icon = SakuIcons.Add,
                            modifier = Modifier.fillMaxWidth(),
                        )
                    }
                }

                AddAssetMode.Tag -> TagPanel(
                    scanner = scanner,
                    onScan = { scan ->
                        val handling = applyTag(scan.payload)
                        if (handling == TagHandling.Applied) {
                            mode = AddAssetMode.Form
                            toast?.show(
                                SakuToastData(
                                    title = "Tag read",
                                    message = "Confirm the balance, then add the holding.",
                                    tone = SakuToastTone.Success,
                                ),
                            )
                        }
                        handling
                    },
                )
            }
        }
    }
}

/** What a scan was worth: the form took it, or the tag was not about this lane's holdings. */
private sealed interface TagHandling {
    data object Applied : TagHandling

    /** A tag with no holding fields on it — a blank card, a membership sticker, a payment card. */
    data object NoDetails : TagHandling

    /** A labelled holding that belongs to the other lane. */
    data class WrongLane(val kind: AssetKind) : TagHandling
}

private val AddAssetModes = listOf(
    SakuSegment(label = "Type it", icon = SakuIcons.Edit),
    SakuSegment(label = "Tap tag", icon = SakuIcons.Nfc),
)

/** The lane's kinds as single-select chips; the kind decides the group the row lands in. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun KindPicker(
    kinds: List<AssetKind>,
    selected: AssetKind,
    onSelect: (AssetKind) -> Unit,
) {
    val colors = SakuTheme.colors
    val spacing = SakuTheme.spacing

    Column(verticalArrangement = Arrangement.spacedBy(spacing.sm)) {
        SakuLabel(text = "Kind", level = LabelLevel.Medium, color = colors.onSurfaceVariant)
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(spacing.sm),
            verticalArrangement = Arrangement.spacedBy(spacing.sm),
        ) {
            kinds.forEach { kind ->
                SakuChip(
                    text = kind.label,
                    variant = SakuChipVariant.Filter,
                    selected = kind == selected,
                    onClick = { onSelect(kind) },
                )
            }
        }
    }
}

/**
 * The waiting room: a reader, a status line that tells the truth about the hardware, and one button.
 *
 * Every state is printed rather than animated away — "NFC is off" and "this build has no reader" are
 * different problems with different fixes, and a spinner covers both of them equally badly.
 */
@Composable
private fun TagPanel(
    scanner: NfcScanner,
    onScan: (NfcScan) -> TagHandling,
    modifier: Modifier = Modifier,
) {
    val colors = SakuTheme.colors
    val semantic = SakuTheme.semantic
    val spacing = SakuTheme.spacing
    val scope = rememberCoroutineScope()

    var scanning by remember { mutableStateOf(false) }
    var lastTagId by remember { mutableStateOf("") }
    var message by remember { mutableStateOf<String?>(null) }

    // Leaving the panel must stop the radio; reader mode is a foreground promise, not a subscription.
    DisposableEffect(scanner) { onDispose { scanner.stop() } }

    val status = scanner.status
    val canScan = status == NfcStatus.Ready || status.isSimulated

    Column(
        modifier = modifier
            .fillMaxWidth()
            .clip(SakuShapes.lg)
            .background(colors.surfaceContainerLow)
            .padding(spacing.lg),
        verticalArrangement = Arrangement.spacedBy(spacing.md),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(SakuShapes.md)
                .background(colors.surfaceContainerLowest)
                .padding(horizontal = spacing.md, vertical = spacing.xl),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(spacing.sm),
        ) {
            Box(
                modifier = Modifier
                    .size(56.dp)
                    .clip(CircleShape)
                    .background(colors.primaryContainer),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = SakuIcons.Nfc,
                    contentDescription = null,
                    tint = colors.onPrimaryContainer,
                    modifier = Modifier.size(26.dp),
                )
            }
            SakuTitle(text = "Hold the tag still", level = TitleLevel.Medium)
            SakuBody(
                text = "Saku reads the name, the institution and the masked tail off the tag. " +
                    "The balance is typed by hand — a figure burned into a sticker is wrong by now.",
                level = BodyLevel.Medium,
                color = colors.onSurfaceVariant,
                textAlign = TextAlign.Center,
            )
            SakuMono(
                text = status.caption(),
                level = MonoLevel.Small,
                color = when (status) {
                    NfcStatus.Ready -> semantic.positive
                    NfcStatus.Disabled -> semantic.warning
                    else -> colors.onSurfaceVariant
                },
                maxLines = 2,
            )
        }

        message?.let { line ->
            SakuMono(
                text = line,
                level = MonoLevel.Small,
                color = colors.onSurfaceVariant,
                maxLines = 3,
            )
        }

        SakuButton(
            text = when {
                scanning -> "Waiting for a tag…"
                status.isSimulated -> "Simulate a tap"
                else -> "Start scanning"
            },
            onClick = {
                scanning = true
                message = null
                scope.launch {
                    val scan = scanner.scan()
                    scanning = false
                    if (scan == null) {
                        message = "No tag in ${NFC_SCAN_WINDOW_MILLIS / 1000}s · the reader stopped waiting."
                        return@launch
                    }
                    lastTagId = scan.tagId
                    message = when (val handling = onScan(scan)) {
                        TagHandling.Applied -> null
                        TagHandling.NoDetails -> "Tag ${scan.tagId} carried no holding details."
                        is TagHandling.WrongLane ->
                            "This tag is ${handling.kind.label} · ${handling.kind.liquidity.label.lowercase()}. " +
                                "Open Funds and add it there."
                    }
                }
            },
            enabled = canScan && !scanning,
            icon = SakuIcons.Nfc,
            modifier = Modifier.fillMaxWidth(),
        )

        if (lastTagId.isNotEmpty() && message == null) {
            SakuMono(
                text = "Last tag · $lastTagId",
                level = MonoLevel.Small,
                color = colors.onSurfaceVariant,
                maxLines = 1,
            )
        }
    }
}

/** The one line the panel is allowed to say about the hardware. */
private fun NfcStatus.caption(): String = when (this) {
    NfcStatus.Ready -> "NFC ready · hold the tag to the top of the phone"
    NfcStatus.Disabled -> "NFC is off · turn it on in system settings"
    NfcStatus.Unsupported -> "No NFC reader here · type the holding in instead"
    NfcStatus.Simulated -> "Simulated tag · this build has no reader"
}

/** Accounts are the holdings that carry a tail; a house or a gold bar does not. */
private val AssetKind.hasAccountNumber: Boolean
    get() = when (this) {
        AssetKind.Debit, AssetKind.Credit, AssetKind.EWallet, AssetKind.Fund -> true
        else -> false
    }

private fun AssetKind.namePlaceholder(): String = when (this) {
    AssetKind.Debit -> "Bank Jago"
    AssetKind.Credit -> "Visa Platinum"
    AssetKind.EWallet -> "GoPay"
    AssetKind.Property -> "House equity"
    AssetKind.Vehicle -> "Toyota Yaris"
    AssetKind.Metal -> "Antam gold"
    AssetKind.Equity -> "IDX blue chips"
    AssetKind.Fund -> "S&P 500 Core"
}

private fun AssetKind.institutionPlaceholder(): String = when (this) {
    AssetKind.Debit, AssetKind.EWallet -> "Everyday debit"
    AssetKind.Credit -> "Statement · Dec 20"
    AssetKind.Property -> "Down payment so far"
    AssetKind.Vehicle -> "2021 · 38,400 km"
    AssetKind.Metal -> "12 g · certified"
    AssetKind.Equity -> "BBCA · TLKM · ASII"
    AssetKind.Fund -> "0.03% ER · auto-invest"
}

/** Keeps the balance field to `digits[.digits]` with at most two decimals. */
private fun sanitizeAmount(input: String): String {
    val filtered = input.filter { it.isDigit() || it == '.' }
    val firstDot = filtered.indexOf('.')
    if (firstDot < 0) return filtered.take(9)

    val whole = filtered.substring(0, firstDot).take(9)
    val decimals = filtered.substring(firstDot + 1).filter { it.isDigit() }.take(2)
    return "$whole.$decimals"
}
