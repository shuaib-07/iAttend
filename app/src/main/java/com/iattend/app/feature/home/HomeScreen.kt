package com.iattend.app.feature.home

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Button
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material.icons.filled.Warning
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.style.TextAlign
import com.iattend.app.core.data.db.Assessment
import com.iattend.app.core.data.db.AssessmentAttemptStatus
import com.iattend.app.core.data.db.OccurrenceStatus
import com.iattend.app.core.data.db.Semester
import com.iattend.app.feature.semester.ArchivedSemesterBanner
import com.iattend.app.feature.semester.SemesterEditorDialog
import com.iattend.app.feature.semester.SemesterSelectorChip
import com.iattend.app.feature.semester.SemesterSwitcherBottomSheet
import com.iattend.app.feature.semester.SemesterViewModel
import androidx.compose.material3.Text
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Calculate
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.foundation.shape.RoundedCornerShape
import com.iattend.app.feature.bunk.BunkSimulatorBottomSheet
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import com.iattend.app.core.navigation.LocalNavigationContentPadding
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import com.iattend.app.core.tutorial.LocalTutorialController
import com.iattend.app.core.tutorial.tutorialTarget
import com.iattend.app.core.ui.ProgressRing
import com.iattend.app.core.ui.LocalTimeFormat
import com.iattend.app.core.ui.formatDateShort
import com.iattend.app.core.ui.formatTime
import com.iattend.app.core.ui.modalsheet.ModalSheet
import java.time.LocalDate

@Composable
@OptIn(ExperimentalMaterial3Api::class)
fun HomeScreen(
    onSubjectClick: (Long) -> Unit,
    onOpenCalendar: (LocalDate) -> Unit,
    onAssessmentClick: ((Long, Long) -> Unit)? = null,
    viewModel: HomeViewModel = hiltViewModel(),
    semesterViewModel: SemesterViewModel = hiltViewModel()
) {
    val state by viewModel.state.collectAsState()
    val semesterState by semesterViewModel.uiState.collectAsState()

    val tutorialSubjectId = LocalTutorialController.current?.tutorialSubjectId
    var showUnmarkedClasses by remember { mutableStateOf(false) }
    var bunkSimulatorSubjectId by remember { mutableStateOf<Long?>(null) }
    var showBunkSimulatorSheet by remember { mutableStateOf(false) }

    val listState = rememberLazyListState()
    val collapseThresholdPx = with(LocalDensity.current) { 80.dp.toPx() }
    val collapseFraction by remember {
        derivedStateOf {
            if (listState.firstVisibleItemIndex > 0) 1f
            else (listState.firstVisibleItemScrollOffset / collapseThresholdPx).coerceIn(0f, 1f)
        }
    }

    Box(modifier = Modifier.fillMaxSize()) {
        if (state.showHomeGradient) {
            AliveGradient(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(280.dp)
            )
        }

        LazyColumn(
            state = listState,
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 16.dp, bottom = LocalNavigationContentPadding.current)
        ) {
        item {
            if ((semesterState.isViewingArchived || semesterState.isViewingInactive) && semesterState.activeSemester != null) {
                ArchivedSemesterBanner(
                    semesterName = semesterState.activeSemester!!.name,
                    isArchived = semesterState.isViewingArchived,
                    onSwitchToCurrent = {
                        val current = semesterState.currentSemesterId?.let { id -> semesterState.semesters.find { it.id == id } }
                            ?: semesterState.semesters.firstOrNull { !it.isArchived }
                            ?: semesterState.semesters.firstOrNull()
                        if (current != null) semesterViewModel.switchSemester(current.id)
                    },
                    modifier = Modifier.padding(bottom = 12.dp)
                )
            }

            GreetingRow(
                collapseFraction = collapseFraction,
                attendancePercentage = state.overallMarkedPercentage,
                hasMarkedClasses = state.overallTotal > 0,
                requiredPercentage = state.requiredPercentageDefault,
                modifier = Modifier.padding(bottom = 20.dp)
            )

            TodayScheduleSection(
                items = state.todaySchedule,
                onItemClick = onOpenCalendar
            )

            if (state.overdueAssessments.isNotEmpty() || state.upcomingAssessments.isNotEmpty()) {
                UpcomingExamsSection(
                    overdueExams = state.overdueAssessments,
                    upcomingExams = state.upcomingAssessments,
                    onAttemptStatusChange = viewModel::updateAssessmentAttemptStatus,
                    onExamClick = { assessment ->
                        if (onAssessmentClick != null) {
                            onAssessmentClick(assessment.subjectId, assessment.id)
                        } else {
                            onOpenCalendar(assessment.date)
                        }
                    },
                    modifier = Modifier.padding(bottom = 24.dp)
                )
            }

            Text("Attendance", style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold))
            Text(
                "Target: ${state.requiredPercentageDefault.toInt()}%",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(bottom = 16.dp)
            )

            AttendanceTrendChart(
                points = state.attendanceTrend,
                thisMonthPercent = state.thisMonthPercent,
                thisSemesterPercent = state.thisSemesterPercent,
                currentPercent = state.overallPercentage,
                currentPercentCaption = state.overallPercentageCaption,
                semesterLabel = state.semesterLabel,
                semesterFallbackNotice = state.semesterFallbackNotice,
                modifier = Modifier.tutorialTarget("attendance_chart")
            )

            Column(verticalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.padding(top = 12.dp)) {
                Text(state.semesterLabel.uppercase(), style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                    HomeMetricCard(
                        "Occurred",
                        state.semesterOccurred,
                        denominator = state.semesterTotalClasses,
                        ringPercent = state.semesterTotalClasses?.let { percentOf(state.semesterOccurred, it) },
                        showRing = true,
                        modifier = Modifier.weight(1f)
                    )
                    HomeMetricCard(
                        "Attended",
                        state.semesterPresent,
                        denominator = state.semesterOccurred,
                        ringPercent = percentOfOrNull(state.semesterPresent, state.semesterOccurred),
                        showRing = true,
                        modifier = Modifier.weight(1f)
                    )
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                    HomeMetricCard(
                        "Absent",
                        state.semesterAbsent,
                        denominator = state.semesterOccurred,
                        ringPercent = percentOfOrNull(state.semesterAbsent, state.semesterOccurred),
                        ringAboveThreshold = false,
                        showRing = true,
                        modifier = Modifier.weight(1f)
                    )
                    HomeMetricCard("Unmarked", state.semesterUnmarked, Modifier.weight(1f)) {
                        showUnmarkedClasses = true
                    }
                }
            }

            Text(
                "SUBJECT BREAKDOWN",
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(top = 20.dp, bottom = 8.dp)
            )
        }

        items(state.subjects, key = { it.subject.id }) { summary ->
            val cardModifier = Modifier.animateItem().let {
                if (summary.subject.id == tutorialSubjectId) it.tutorialTarget("subject_summary_card") else it
            }
            SubjectSummaryCard(
                summary = summary,
                onClick = { onSubjectClick(summary.subject.id) },
                onOpenBunkSimulator = { subjId ->
                    bunkSimulatorSubjectId = subjId
                    showBunkSimulatorSheet = true
                },
                modifier = cardModifier
            )
        }
    }

    if (showUnmarkedClasses) {
        val subjectsById = state.subjects.associate { it.subject.id to it.subject }
        ModalSheet(visible = true, onVisibleChange = { showUnmarkedClasses = it }) {
            Column(modifier = Modifier.fillMaxWidth().fillMaxHeight(0.82f).padding(20.dp)) {
                Text("Past unmarked classes", style = MaterialTheme.typography.titleLarge)
                Text(
                    state.semesterLabel,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(top = 4.dp, bottom = 12.dp)
                )
                HorizontalDivider()
                if (state.pastUnmarkedClasses.isEmpty()) {
                    Box(modifier = Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) {
                        Text("You’re all caught up", color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                } else {
                    LazyColumn(modifier = Modifier.weight(1f)) {
                        items(state.pastUnmarkedClasses, key = { it.id }) { occurrence ->
                            val subject = subjectsById[occurrence.subjectId]
                            val time = listOfNotNull(
                                occurrence.startTime?.let { formatTime(it, LocalTimeFormat.current) },
                                occurrence.endTime?.let { formatTime(it, LocalTimeFormat.current) }
                            ).joinToString(" – ")
                            val room = occurrence.roomNumber?.takeIf { it.isNotBlank() }?.let { " · Room $it" }.orEmpty()
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(MaterialTheme.shapes.medium)
                                    .clickable {
                                        showUnmarkedClasses = false
                                        onOpenCalendar(occurrence.date)
                                    }
                                    .padding(vertical = 12.dp, horizontal = 4.dp)
                            ) {
                                Text(subject?.name ?: "Class", style = MaterialTheme.typography.titleSmall)
                                Text(
                                    "${formatDateShort(occurrence.date)}${if (time.isNotBlank()) " · $time" else ""}$room",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            HorizontalDivider()
                        }
                    }
                }
                Button(onClick = { showUnmarkedClasses = false }, modifier = Modifier.fillMaxWidth().padding(top = 12.dp)) {
                    Text("Close")
                }
            }
        }
    }

    if (showBunkSimulatorSheet) {
        BunkSimulatorBottomSheet(
            initialSubjectId = bunkSimulatorSubjectId,
            onDismiss = { showBunkSimulatorSheet = false }
        )
    }
    }
}

@Composable
private fun HomeMetricCard(
    label: String,
    count: Int,
    modifier: Modifier = Modifier,
    onClick: (() -> Unit)? = null
) = HomeMetricCard(label, count, null, null, true, false, modifier, onClick)

@Composable
private fun HomeMetricCard(
    label: String,
    count: Int,
    denominator: Int?,
    ringPercent: Float?,
    ringAboveThreshold: Boolean = true,
    showRing: Boolean = false,
    modifier: Modifier = Modifier,
    onClick: (() -> Unit)? = null
) {
    Card(
        modifier = modifier
            .fillMaxWidth()
            .then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 62.dp)
                .padding(horizontal = 12.dp, vertical = 10.dp),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    if (denominator != null) "$count / $denominator" else count.toString(),
                    style = MaterialTheme.typography.titleSmall,
                    maxLines = 1,
                    softWrap = false
                )
                Text(label, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            if (showRing) {
                ProgressRing(
                    percentage = ringPercent ?: 0f,
                    aboveThreshold = ringAboveThreshold,
                    size = 42.dp,
                    strokeWidth = 4.dp,
                    textStyle = MaterialTheme.typography.labelSmall,
                    showPercentageText = ringPercent != null
                )
            }
        }
    }
}

private fun percentOf(value: Int, total: Int): Float =
    if (total <= 0) 0f else value * 100f / total

private fun percentOfOrNull(value: Int, total: Int): Float? =
    if (total <= 0) null else percentOf(value, total)

@Composable
private fun SubjectSummaryCard(
    summary: SubjectSummary,
    onClick: () -> Unit,
    onOpenBunkSimulator: (Long) -> Unit,
    modifier: Modifier = Modifier
) {
    Card(modifier = modifier.fillMaxWidth().padding(vertical = 3.dp).clickable(onClick = onClick)) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 7.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(modifier = Modifier.size(14.dp).background(Color(summary.subject.colorArgb), CircleShape))
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(1.dp)) {
                Text(summary.subject.name, style = MaterialTheme.typography.bodyLarge)
                summary.subject.teacherName?.let {
                    Text(it, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                Text(
                    "${summary.total} classes occurred · ${summary.attended} Present · ${summary.stats.totalOverall ?: summary.total} Total",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                val needed = summary.stats.classesNeeded
                val canSkip = summary.stats.classesCanSkip
                val remaining = summary.stats.remaining
                val hasActiveRemainingClasses = remaining != null && remaining > 0

                if (hasActiveRemainingClasses) {
                    val (pillBg, pillContent) = when {
                        needed != null && needed > 0 ->
                            MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.65f) to MaterialTheme.colorScheme.error
                        canSkip != null && canSkip >= 2 ->
                            MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.65f) to MaterialTheme.colorScheme.primary
                        else ->
                            MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.65f) to MaterialTheme.colorScheme.tertiary
                    }
                    Box(
                        modifier = Modifier
                            .padding(top = 1.dp)
                            .clip(RoundedCornerShape(50))
                            .background(pillBg)
                            .clickable { onOpenBunkSimulator(summary.subject.id) }
                            .padding(horizontal = 8.dp, vertical = 2.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.Calculate,
                                contentDescription = "Bunk Simulator",
                                tint = pillContent,
                                modifier = Modifier.size(12.dp)
                            )
                            Text(
                                text = when {
                                    needed == null -> "Bunk Simulator"
                                    needed > 0 -> "Needs $needed more to hit ${summary.requiredPercentage.toInt()}%"
                                    else -> "Can skip $canSkip and stay above ${summary.requiredPercentage.toInt()}%"
                                },
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = pillContent
                            )
                        }
                    }
                }
            }
            val belowThreshold = summary.total > 0 && summary.percentage < summary.requiredPercentage
            ProgressRing(
                percentage = summary.percentage,
                aboveThreshold = !belowThreshold,
                size = 52.dp,
                strokeWidth = 5.dp,
                textStyle = MaterialTheme.typography.labelMedium
            )
        }
    }
}

@Composable
private fun TodayScheduleSection(
    items: List<TodayScheduleItem>,
    onItemClick: (LocalDate) -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(bottom = 24.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                "Today's Schedule",
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
            )
            Text(
                "${items.size} item${if (items.size != 1) "s" else ""}",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        if (items.isEmpty()) Text("No classes, tests or exams scheduled today.", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        items.forEach { item ->
            when (item) {
                is TodayScheduleItem.ClassItem -> {
                    ClassScheduleCard(
                        item = item,
                        onClick = { onItemClick(item.occurrence.date) }
                    )
                }
                is TodayScheduleItem.AssessmentItem -> {
                    AssessmentScheduleCard(
                        item = item,
                        onClick = { onItemClick(item.assessment.date) }
                    )
                }
            }
        }
    }
}

@Composable
private fun ClassScheduleCard(
    item: TodayScheduleItem.ClassItem,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val subject = item.subject
    val occurrence = item.occurrence
    val timeStr = occurrence.startTime?.let { formatTime(it, LocalTimeFormat.current) } ?: ""

    Card(
        modifier = modifier
            .fillMaxWidth()
            .clickable(onClick = onClick),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)
        )
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(12.dp)
                        .background(
                            color = subject?.colorArgb?.let { Color(it) } ?: MaterialTheme.colorScheme.primary,
                            shape = CircleShape
                        )
                )
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        subject?.name ?: "Class",
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold)
                    )
                    Text(
                        buildString {
                            if (timeStr.isNotBlank()) append(timeStr)
                            occurrence.roomNumber?.takeIf { it.isNotBlank() }?.let {
                                if (isNotEmpty()) append(" · ")
                                append(it)
                            }
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                if (occurrence.status != OccurrenceStatus.UNMARKED) {
                    Text(
                        occurrence.status.name,
                        style = MaterialTheme.typography.labelSmall,
                        color = when (occurrence.status) {
                            OccurrenceStatus.PRESENT -> MaterialTheme.colorScheme.primary
                            OccurrenceStatus.ABSENT -> MaterialTheme.colorScheme.error
                            OccurrenceStatus.CANCELLED -> MaterialTheme.colorScheme.outline
                            else -> MaterialTheme.colorScheme.onSurfaceVariant
                        }
                    )
                }
            }

            // Linked tests nested inside class card
            item.linkedTests.forEach { test ->
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.surface
                    )
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 10.dp, vertical = 6.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Row(
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    test.type.name,
                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                    color = MaterialTheme.colorScheme.primary
                                )
                                Text(
                                    test.title ?: test.type.name,
                                    style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium)
                                )
                            }
                            test.totalMarks?.let { marks ->
                                Text(
                                    "Total marks: ${if (marks % 1.0 == 0.0) marks.toInt().toString() else marks.toString()}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                        if (test.attemptStatus != AssessmentAttemptStatus.PENDING) {
                            Text(
                                test.attemptStatus.name,
                                style = MaterialTheme.typography.labelSmall,
                                color = if (test.attemptStatus == AssessmentAttemptStatus.ATTEMPTED)
                                    MaterialTheme.colorScheme.primary
                                else
                                    MaterialTheme.colorScheme.error
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun AssessmentScheduleCard(
    item: TodayScheduleItem.AssessmentItem,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val assessment = item.assessment
    val subject = item.subject
    val timeStr = formatTime(assessment.startTime, LocalTimeFormat.current)

    Card(
        modifier = modifier
            .fillMaxWidth()
            .clickable(onClick = onClick),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.4f)
        )
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(12.dp)
                    .background(
                        color = subject?.colorArgb?.let { Color(it) } ?: MaterialTheme.colorScheme.secondary,
                        shape = CircleShape
                    )
            )
            Column(modifier = Modifier.weight(1f)) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        assessment.type.name,
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.secondary
                    )
                    Text(
                        assessment.title ?: assessment.type.name,
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold)
                    )
                }
                Text(
                    buildString {
                        subject?.name?.let { append(it) }
                        if (timeStr.isNotBlank()) {
                            if (isNotEmpty()) append(" · ")
                            append(timeStr)
                        }
                        assessment.totalMarks?.let { marks ->
                            if (isNotEmpty()) append(" · ")
                            val formattedMarks = if (marks % 1.0 == 0.0) marks.toInt().toString() else marks.toString()
                            append("$formattedMarks marks")
                        }
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            if (assessment.needsRescheduling) {
                Text(
                    "Needs Rescheduling",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.error
                )
            } else if (assessment.attemptStatus != AssessmentAttemptStatus.PENDING) {
                Text(
                    assessment.attemptStatus.name,
                    style = MaterialTheme.typography.labelSmall,
                    color = if (assessment.attemptStatus == AssessmentAttemptStatus.ATTEMPTED)
                        MaterialTheme.colorScheme.primary
                    else
                        MaterialTheme.colorScheme.error
                )
            }
        }
    }
}

private fun formatExamCountdown(date: LocalDate, today: LocalDate): String {
    val days = java.time.temporal.ChronoUnit.DAYS.between(today, date)
    return when {
        days < -1 -> "${-days}d ago"
        days == -1L -> "Yesterday"
        days == 0L -> "Today"
        days == 1L -> "Tomorrow"
        else -> "In ${days}d"
    }
}

@Composable
private fun UpcomingExamsSection(
    overdueExams: List<UpcomingAssessmentItem>,
    upcomingExams: List<UpcomingAssessmentItem>,
    onAttemptStatusChange: (Long, AssessmentAttemptStatus) -> Unit,
    onExamClick: (Assessment) -> Unit,
    modifier: Modifier = Modifier
) {
    val today = LocalDate.now()
    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        if (overdueExams.isNotEmpty()) {
            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.5f)
                ),
                shape = RoundedCornerShape(14.dp)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            Icons.Default.Warning,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.error,
                            modifier = Modifier.size(18.dp)
                        )
                        Text(
                            "Unmarked past exams (${overdueExams.size})",
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                            color = MaterialTheme.colorScheme.onErrorContainer
                        )
                    }
                    overdueExams.forEach { item ->
                        UpcomingExamCard(
                            item = item,
                            today = today,
                            onAttemptStatusChange = onAttemptStatusChange,
                            onClick = { onExamClick(item.assessment) }
                        )
                    }
                }
            }
        }

        if (upcomingExams.isNotEmpty()) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    "Upcoming exams",
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
                )
                Text(
                    "${upcomingExams.size} scheduled",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            upcomingExams.forEach { item ->
                UpcomingExamCard(
                    item = item,
                    today = today,
                    onAttemptStatusChange = onAttemptStatusChange,
                    onClick = { onExamClick(item.assessment) }
                )
            }
        }
    }
}

@Composable
private fun UpcomingExamCard(
    item: UpcomingAssessmentItem,
    today: LocalDate,
    onAttemptStatusChange: (Long, AssessmentAttemptStatus) -> Unit,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val assessment = item.assessment
    val subject = item.subject
    val timeStr = formatTime(assessment.startTime, LocalTimeFormat.current)
    val countdown = formatExamCountdown(assessment.date, today)
    val haptics = LocalHapticFeedback.current

    Card(
        modifier = modifier
            .fillMaxWidth()
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(14.dp),
        colors = CardDefaults.cardColors(
            containerColor = if (item.isOverdue) {
                MaterialTheme.colorScheme.surface
            } else {
                MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.35f)
            }
        )
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(12.dp)
                        .background(
                            color = subject?.colorArgb?.let { Color(it) } ?: MaterialTheme.colorScheme.secondary,
                            shape = CircleShape
                        )
                )
                Column(modifier = Modifier.weight(1f)) {
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            assessment.type.name,
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                            color = MaterialTheme.colorScheme.secondary
                        )
                        Text(
                            assessment.title ?: assessment.type.name,
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold)
                        )
                    }
                    val datePart = buildString {
                        append(formatDateShort(assessment.date))
                        if (timeStr.isNotBlank()) {
                            append(", ")
                            append(timeStr)
                        }
                    }
                    val marksPart = assessment.totalMarks?.let { marks ->
                        val formattedMarks = if (marks % 1.0 == 0.0) marks.toInt().toString() else marks.toString()
                        " ($formattedMarks marks)"
                    }.orEmpty()
                    Text(
                        buildString {
                            subject?.name?.let {
                                append(it)
                                append(" – ")
                            }
                            append(datePart)
                            append(marksPart)
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = if (item.isOverdue) MaterialTheme.colorScheme.errorContainer else MaterialTheme.colorScheme.tertiaryContainer,
                    modifier = Modifier.padding(start = 4.dp)
                ) {
                    Text(
                        text = countdown,
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                        color = if (item.isOverdue) MaterialTheme.colorScheme.onErrorContainer else MaterialTheme.colorScheme.onTertiaryContainer,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                    )
                }
            }

            // Quick actions
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                FilterChip(
                    selected = assessment.attemptStatus == AssessmentAttemptStatus.MISSED,
                    onClick = {
                        haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                        val next = if (assessment.attemptStatus == AssessmentAttemptStatus.MISSED)
                            AssessmentAttemptStatus.PENDING else AssessmentAttemptStatus.MISSED
                        onAttemptStatusChange(assessment.id, next)
                    },
                    label = {
                        Text(
                            "Missed",
                            textAlign = TextAlign.Center,
                            modifier = Modifier.fillMaxWidth(),
                            style = MaterialTheme.typography.labelSmall
                        )
                    },
                    shape = MaterialTheme.shapes.small,
                    modifier = Modifier.weight(1f)
                )
                FilterChip(
                    selected = assessment.attemptStatus == AssessmentAttemptStatus.ATTEMPTED,
                    onClick = {
                        haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                        val next = if (assessment.attemptStatus == AssessmentAttemptStatus.ATTEMPTED)
                            AssessmentAttemptStatus.PENDING else AssessmentAttemptStatus.ATTEMPTED
                        onAttemptStatusChange(assessment.id, next)
                    },
                    label = {
                        Text(
                            "Attempted",
                            textAlign = TextAlign.Center,
                            modifier = Modifier.fillMaxWidth(),
                            style = MaterialTheme.typography.labelSmall
                        )
                    },
                    shape = MaterialTheme.shapes.small,
                    modifier = Modifier.weight(1f)
                )
            }
        }
    }
}
