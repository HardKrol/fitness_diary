package com.fitnessdiary.app

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Surface
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.fitnessdiary.app.ui.theme.FitnessDiaryTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            FitnessDiaryTheme {
                val fitnessViewModel: FitnessViewModel = viewModel(
                    factory = FitnessViewModel.factory(applicationContext),
                )
                FitnessDiaryApp(fitnessViewModel)
            }
        }
    }
}

@Composable
private fun FitnessDiaryApp(viewModel: FitnessViewModel) {
    val page = viewModel.page
    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        bottomBar = {
            Surface(color = MaterialTheme.colorScheme.surfaceContainer) {
                Row(
                    Modifier.fillMaxWidth().height(52.dp).padding(horizontal = 8.dp),
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    BottomTab(
                        "Календарь",
                        page == AppPage.CALENDAR || page == AppPage.WORKOUT,
                        viewModel::openCalendar,
                    )
                    BottomTab(
                        "10ПМ",
                        page in setOf(
                            AppPage.TEN_RM_LIST,
                            AppPage.TEN_RM_DETAIL,
                            AppPage.TEN_RM_EDITOR,
                            AppPage.CYCLE_SETUP,
                        ),
                        viewModel::openTenRmList,
                    )
                }
            }
        },
    ) { padding ->
        Column(Modifier.padding(padding)) {
            viewModel.error?.let { message ->
                Text(
                    text = message,
                    color = MaterialTheme.colorScheme.error,
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { viewModel.clearError() }
                        .padding(horizontal = 18.dp, vertical = 8.dp),
                )
            }
            when (page) {
                AppPage.CALENDAR -> CalendarScreen(viewModel)
                AppPage.WORKOUT -> WorkoutScreen(viewModel)
                AppPage.TEN_RM_LIST -> TenRmListScreen(viewModel)
                AppPage.TEN_RM_DETAIL -> TenRmDetailScreen(viewModel)
                AppPage.TEN_RM_EDITOR -> TenRmEditorScreen(viewModel)
                AppPage.CYCLE_SETUP -> CycleSetupScreen(viewModel)
            }
        }
    }
}

@Composable
private fun RowScope.BottomTab(label: String, selected: Boolean, onClick: () -> Unit) {
    Text(
        text = label,
        color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
        style = MaterialTheme.typography.bodyMedium,
        fontWeight = FontWeight.SemiBold,
        textAlign = TextAlign.Center,
        modifier = Modifier
            .weight(1f)
            .clickable(onClick = onClick)
            .padding(vertical = 14.dp),
    )
}
