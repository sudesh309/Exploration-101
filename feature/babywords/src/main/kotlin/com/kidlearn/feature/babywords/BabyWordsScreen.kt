package com.kidlearn.feature.babywords

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Card
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.kidlearn.domain.model.BabyActivity
import com.kidlearn.domain.model.WordStage
import com.kidlearn.ui.components.BigButton
import com.kidlearn.ui.components.KidTopBar
import com.kidlearn.ui.components.LoadingBox

/**
 * A one-minute read for the grown-up. Deliberately plain: no sound, video, pictures or
 * animation, so there is nothing here to hold a baby's attention.
 */
@Composable
fun BabyWordsScreen(viewModel: BabyWordsViewModel, onBack: () -> Unit) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    var showAll by rememberSaveable { mutableStateOf(false) }
    var showLibrary by rememberSaveable { mutableStateOf(false) }
    var showTips by rememberSaveable { mutableStateOf(false) }
    var adding by rememberSaveable { mutableStateOf(false) }
    var editing by remember { mutableStateOf<WordItem?>(null) }

    Scaffold(topBar = { KidTopBar("Baby words", onBack = onBack) }) { padding ->
        if (state.loading) {
            LoadingBox(Modifier.padding(padding))
            return@Scaffold
        }
        LazyColumn(
            Modifier.fillMaxSize().padding(padding),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            item(key = "intro") {
                Text(
                    "This page is for you, not your baby. Read it, put the phone away, and use the words in your day.",
                    style = MaterialTheme.typography.bodyLarge,
                )
            }
            item(key = "focus-title") { Text("This week's words", style = MaterialTheme.typography.titleLarge) }
            if (state.focus.isEmpty()) {
                item(key = "focus-empty") { Text("Your baby says every word here. Add your own words below.") }
            }
            items(state.focus, key = { "focus-${it.word.id}" }) { item ->
                WordCard(item, showPlay = true, onStage = { viewModel.setStage(item.word, it) }, onEdit = { editing = item })
            }
            item(key = "today-title") {
                Column {
                    Text("Today's activities", style = MaterialTheme.typography.titleLarge)
                    Text("A few minutes each. Do the ones that fit your day and stop when your baby has had enough.")
                }
            }
            items(state.today, key = { "today-${it.id}" }) { ActivityCard(it, showArea = true) }
            item(key = "done") { BigButton("Got it, phone away", onClick = onBack) }
            item(key = "journal") {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Word journal", style = MaterialTheme.typography.titleLarge)
                    Text("Understands: ${state.understands}   Says: ${state.says}", style = MaterialTheme.typography.titleMedium)
                    Text(
                        "Any sound used the same way each time counts as a word, such as \"ba\" for ball. So does a word in any language.",
                        style = MaterialTheme.typography.bodyMedium,
                    )
                    OutlinedButton(onClick = { adding = true }, modifier = Modifier.fillMaxWidth()) { Text("Add a family word (a name, a pet, a toy)") }
                    OutlinedButton(onClick = { showAll = !showAll }, modifier = Modifier.fillMaxWidth()) {
                        Text(if (showAll) "Hide all words" else "Show all words")
                    }
                }
            }
            if (showAll) {
                state.groups.forEach { (category, words) ->
                    item(key = "group-$category") { Text(category, style = MaterialTheme.typography.titleMedium) }
                    items(words, key = { "all-${it.word.id}" }) { item ->
                        WordCard(item, showPlay = false, onStage = { viewModel.setStage(item.word, it) }, onEdit = { editing = item })
                    }
                }
            }
            item(key = "library-toggle") {
                OutlinedButton(onClick = { showLibrary = !showLibrary }, modifier = Modifier.fillMaxWidth()) {
                    Text(if (showLibrary) "Hide all activities" else "Show all activities")
                }
            }
            if (showLibrary) {
                state.library.forEach { (area, activities) ->
                    item(key = "area-$area") { Text(area, style = MaterialTheme.typography.titleMedium) }
                    items(activities, key = { "library-${it.id}" }) { ActivityCard(it, showArea = false) }
                }
            }
            item(key = "tips") {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(onClick = { showTips = !showTips }, modifier = Modifier.fillMaxWidth()) {
                        Text(if (showTips) "Hide tips" else "Daily habits for parents, and when to ask a doctor")
                    }
                    if (showTips) {
                        TIPS.forEach { (heading, tips) ->
                            Text(heading, style = MaterialTheme.typography.titleMedium)
                            tips.forEach { Text("• $it", style = MaterialTheme.typography.bodyLarge) }
                        }
                    }
                }
            }
        }
    }

    if (adding) {
        WordDialog(
            title = "Add a family word",
            word = "",
            homeWord = "",
            wordEditable = true,
            onSave = { word, home -> viewModel.addWord(word, home); adding = false },
            onDismiss = { adding = false },
        )
    }
    editing?.let { item ->
        WordDialog(
            title = item.word.text,
            word = item.word.text,
            homeWord = item.homeWord.orEmpty(),
            wordEditable = false,
            onSave = { _, home -> viewModel.setHomeWord(item.word, home); editing = null },
            onDismiss = { editing = null },
            onRemove = if (item.word.isCustom) ({ viewModel.removeWord(item.word); editing = null }) else null,
        )
    }
}

@Composable
private fun ActivityCard(activity: BabyActivity, showArea: Boolean) {
    Card(Modifier.fillMaxWidth()) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            if (showArea) Text(activity.area, style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)
            Text(activity.title, style = MaterialTheme.typography.titleMedium)
            Text(activity.moment, style = MaterialTheme.typography.bodyMedium)
            Text(activity.steps, style = MaterialTheme.typography.bodyLarge)
        }
    }
}

@Composable
private fun WordCard(item: WordItem, showPlay: Boolean, onStage: (WordStage) -> Unit, onEdit: () -> Unit) {
    Card(Modifier.fillMaxWidth()) {
        Column(Modifier.padding(horizontal = 16.dp, vertical = 10.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Row {
                Column(Modifier.weight(1f)) {
                    Text(item.word.text, style = MaterialTheme.typography.titleLarge)
                    item.homeWord?.let { Text(it, style = MaterialTheme.typography.titleMedium) }
                }
                TextButton(onClick = onEdit) { Text(if (item.homeWord == null) "Add translation" else "Edit") }
            }
            if (showPlay) Text(item.word.play, style = MaterialTheme.typography.bodyLarge)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                FilterChip(
                    selected = item.stage != WordStage.NEW,
                    onClick = { onStage(if (item.stage == WordStage.NEW) WordStage.UNDERSTANDS else WordStage.NEW) },
                    label = { Text("Understands") },
                )
                FilterChip(
                    selected = item.stage == WordStage.SAYS,
                    onClick = { onStage(if (item.stage == WordStage.SAYS) WordStage.UNDERSTANDS else WordStage.SAYS) },
                    label = { Text("Says") },
                )
            }
        }
    }
}

@Composable
private fun WordDialog(
    title: String,
    word: String,
    homeWord: String,
    wordEditable: Boolean,
    onSave: (word: String, homeWord: String) -> Unit,
    onDismiss: () -> Unit,
    onRemove: (() -> Unit)? = null,
) {
    var wordText by rememberSaveable { mutableStateOf(word) }
    var homeText by rememberSaveable { mutableStateOf(homeWord) }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                if (wordEditable) {
                    OutlinedTextField(wordText, { wordText = it.take(MAX_WORD) }, label = { Text("Word or name") }, singleLine = true)
                }
                OutlinedTextField(homeText, { homeText = it.take(MAX_WORD) }, label = { Text("In your home language (optional)") }, singleLine = true)
                if (onRemove != null) TextButton(onClick = onRemove) { Text("Remove this word") }
            }
        },
        confirmButton = { TextButton(onClick = { onSave(wordText, homeText) }, enabled = wordText.isNotBlank()) { Text("Save") } },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } },
    )
}

private const val MAX_WORD = 40

private val TIPS = listOf(
    "Talking" to listOf(
        "Follow your baby's eyes and name what they are looking at.",
        "Say one thing, then wait about five seconds. A look, a point or a sound is an answer.",
        "Repeat the same few words many times a day, during meals, baths, dressing and walks.",
        "Build on what they say. \"Ba!\" can become \"Yes, ball! Big ball!\"",
        "Speak the language you are most comfortable in. Growing up with two languages is fine.",
    ),
    "Thinking" to listOf(
        "Let your baby try before you help. A little struggle is how they work things out.",
        "Offer two or three toys at a time and swap them every few days. Household things work well.",
        "Repeating the same game is learning, not boredom.",
    ),
    "Moving, sleeping and eating" to listOf(
        "Aim for about 3 hours of movement spread over the day. Crawling, climbing and playing all count.",
        "Avoid more than 1 hour at a time strapped in a pram, high chair or carrier.",
        "Most 1-year-olds need 11 to 14 hours of sleep in 24 hours, including naps.",
        "Let your baby touch food and feed themselves, even when it is messy. Always sit with them while they eat.",
    ),
    "Behaviour" to listOf(
        "Keep meals, naps and bedtime in the same order each day. Knowing what comes next is calming.",
        "Use few rules, the same ones from every adult at home. Distract or move your baby rather than punish.",
        "Never hit or shake a baby. If you feel overwhelmed, put them safely in the cot and take a few minutes.",
        "Babies copy you. Calm voices, \"please\" and putting your own phone away all get copied.",
    ),
    "Screens" to listOf(
        "Screen time is not recommended at this age. Live video calls with family are the usual exception.",
        "Turn off background TV, and keep phones away from meals and bedtime.",
    ),
    "When to ask a doctor" to listOf(
        "Babies differ a lot. By 15 months most try one or two words besides \"mama\" and \"dada\", and take a few steps.",
        "Talk to your doctor if your baby loses words or skills, doesn't react to sounds or their name, isn't pointing " +
            "by about 15 to 18 months, isn't walking by 18 months, or if anything worries you. Asking early is always fine.",
    ),
)
