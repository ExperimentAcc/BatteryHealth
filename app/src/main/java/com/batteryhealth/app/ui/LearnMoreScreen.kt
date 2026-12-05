package com.batteryhealth.app.ui

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LargeTopAppBar
import androidx.compose.material3.ListItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.unit.dp

private data class InfoItem(val title: String, val body: String)

private val compatibleDevices = listOf(
    InfoItem(
        "Android 9 through Android 15",
        "Battery Health works on any phone or tablet running Android 9 (API 28) up to Android 15 (API 35). " +
            "It reads the battery's own fuel-gauge numbers through Shizuku — it never guesses."
    ),
    InfoItem(
        "Capacity vs. cycle count",
        "Most devices (Pixel, Samsung, Xiaomi, OnePlus, Motorola, Nothing, Vivo) expose the design capacity and the " +
            "\"learned\" full-charge capacity, which is all that's needed for Maximum capacity. " +
            "Cycle count is different: many makers lock it inside the kernel or the battery firmware."
    ),
    InfoItem(
        "When the cycle count says \"Not exposed by device\"",
        "Some brands — Vivo Funtouch OS is a common example — hide the cycle counter from every app, even with Shizuku. " +
            "This is a limit set by the manufacturer, not an error. Your capacity and health percentage are still accurate."
    ),
    InfoItem(
        "Fallbacks used for compatibility",
        "The app first reads dumpsys batterystats, then falls back to the kernel power-supply files " +
            "(charge_full, charge_full_design, cycle_count) and finally to the saved battery ASOC value from dumpsys battery."
    )
)

private val cycleLifespans = listOf(
    InfoItem(
        "Standard lithium-ion: 500–800 cycles",
        "Most phones keep around 80% of their original capacity after roughly 500 to 800 full charge cycles. " +
            "That is typically two to three years of daily use."
    ),
    InfoItem(
        "Silicon-carbon / high-endurance: 1,000–1,600 cycles",
        "Newer silicon-carbon and high-endurance cells are built to last longer and often hold 80% after 1,000 to 1,600 cycles, " +
            "even though they pack more capacity into the same space."
    ),
    InfoItem(
        "What counts as one cycle?",
        "A cycle is a total of 100% of charge used, not a single plug-in. Using 50% today and 50% tomorrow adds up to one cycle."
    )
)

private val healthRanges = listOf(
    InfoItem(
        "90–100%  ·  Like new",
        "You will not notice any difference from day one. Battery life is essentially what the manufacturer advertised."
    ),
    InfoItem(
        "80–89%  ·  Normal",
        "A small, expected drop. Heavy days may end with a little less charge, but daily use is unaffected."
    ),
    InfoItem(
        "70–79%  ·  Degraded",
        "Runtime is clearly shorter. You may need a top-up in the afternoon, and the phone may feel warmer while charging."
    ),
    InfoItem(
        "Below 70%  ·  Service recommended",
        "Battery life is much shorter and sudden drops or slowdowns can happen. A battery replacement will make the phone feel new again."
    )
)

private val degradation = listOf(
    InfoItem(
        "Heat",
        "High temperature is the biggest enemy. Hot cars, direct sun, gaming while charging and thick cases speed up chemical wear."
    ),
    InfoItem(
        "Voltage stress (0% and 100%)",
        "Sitting at 100%, or running down to 0%, puts extra strain on the cell. The 20–80% range is the gentlest."
    ),
    InfoItem(
        "Calendar aging",
        "Batteries lose capacity just by getting older, even when barely used. Part of the wear is unavoidable."
    ),
    InfoItem(
        "Habits that slow wear",
        "• Keep the charge between 20% and 80% when you can.\n" +
            "• Turn on Adaptive / Optimized charging or an 80% charge limit if your phone offers one.\n" +
            "• Avoid charging in hot places or under a pillow.\n" +
            "• Use fast charging only when you need it.\n" +
            "• If storing a phone long-term, leave it around 50%."
    )
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LearnMoreScreen(onBack: () -> Unit) {
    val scrollBehavior = TopAppBarDefaults.exitUntilCollapsedScrollBehavior()
    val surface = MaterialTheme.colorScheme.surface

    Scaffold(
        modifier = Modifier
            .fillMaxSize()
            .nestedScroll(scrollBehavior.nestedScrollConnection),
        containerColor = surface,
        topBar = {
            LargeTopAppBar(
                title = { Text("Learn more") },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                    }
                },
                colors = TopAppBarDefaults.largeTopAppBarColors(
                    containerColor = surface,
                    scrolledContainerColor = surface
                ),
                scrollBehavior = scrollBehavior
            )
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(top = padding.calculateTopPadding())
                .verticalScroll(rememberScrollState())
                .padding(bottom = padding.calculateBottomPadding() + 24.dp)
        ) {
            InfoSection("Compatible Android devices", compatibleDevices)
            InfoSection("Recommended battery cycle lifespans", cycleLifespans)
            InfoSection("What your battery health means", healthRanges)
            InfoSection("How batteries degrade", degradation)
            FooterText("Battery Health only reads data when you tap Sync now. Close Shizuku afterwards — your saved results remain available.")
        }
    }
}

@Composable
private fun InfoSection(title: String, items: List<InfoItem>) {
    PreferenceCategory(title)
    PreferenceGroup {
        items.forEachIndexed { index, item ->
            if (index > 0) GroupDivider()
            ListItem(
                colors = TransparentListItemColors(),
                headlineContent = { Text(item.title) },
                supportingContent = { Text(item.body) }
            )
        }
    }
}
