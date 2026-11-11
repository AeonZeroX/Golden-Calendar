package com.droid.sunrisecalendar

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.lifecycle.viewmodel.compose.viewModel
import com.droid.sunrisecalendar.data.CalendarRepository
import com.droid.sunrisecalendar.data.SqliteCalendarDataSource
import com.droid.sunrisecalendar.ui.CalendarViewModel
import com.droid.sunrisecalendar.ui.SunriseCalendarApp
import com.droid.sunrisecalendar.ui.theme.SunriseCalendarTheme
import com.droid.sunrisecalendar.widget.SunriseWidgetProvider
import java.time.LocalDate

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        val today = LocalDate.now()
        val sqliteDataSource = SqliteCalendarDataSource(applicationContext, anchorDate = today)
        val repository = CalendarRepository(dataSource = sqliteDataSource, anchorDate = today)

        setContent {
            SunriseCalendarTheme {
                val calendarViewModel: CalendarViewModel = viewModel(
                    factory = CalendarViewModel.Factory(
                        repository = repository,
                        initialDate = today,
                        onWidgetChanged = {
                            SunriseWidgetProvider.refreshAllWidgets(applicationContext)
                        }
                    )
                )
                SunriseCalendarApp(
                    viewModel = calendarViewModel,
                    onRefreshSystemWidget = {
                        SunriseWidgetProvider.refreshAllWidgets(applicationContext)
                    }
                )
            }
        }
    }
}
