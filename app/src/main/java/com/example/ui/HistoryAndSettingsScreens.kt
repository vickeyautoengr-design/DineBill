package com.example.ui

import android.app.DatePickerDialog
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.CalendarToday
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.ReceiptLong
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.TableChart
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.Bill
import com.example.data.PaymentMethod
import com.example.data.formatDateKeyDisplay
import com.example.data.formatRupees
import com.example.ui.theme.JetBrainsMono
import com.example.util.BackupAndExportManager
import kotlinx.coroutines.launch
import java.util.Calendar
import java.util.Locale

@Composable
fun BillHistoryScreen(
    allBills: List<Bill>,
    onBillClick: (Bill) -> Unit,
    onBuildCsv: (List<Bill>) -> String = { "" },
    onShowToast: (String) -> Unit = {}
) {
    val context = LocalContext.current
    val strings = LocalAppStrings.current
    val coroutineScope = rememberCoroutineScope()
    var searchQuery by remember { mutableStateOf("") }
    var methodFilter by remember { mutableStateOf<PaymentMethod?>(null) }
    var dateFilter by remember { mutableStateOf<String?>(null) }

    val filteredBills = remember(allBills, searchQuery, methodFilter, dateFilter) {
        allBills.filter { bill ->
            val q = searchQuery.trim()
            val matchesQuery = q.isEmpty() ||
                bill.billCode.contains(q, ignoreCase = true) ||
                bill.billNumber.toString().contains(q) ||
                bill.dateKey.contains(q, ignoreCase = true) ||
                formatDateKeyDisplay(bill.dateKey).contains(q, ignoreCase = true)
            val matchesMethod = methodFilter == null || bill.method == methodFilter
            val matchesDate = dateFilter == null || bill.dateKey == dateFilter
            matchesQuery && matchesMethod && matchesDate
        }
    }
    val totalFilteredPaise = remember(filteredBills) { filteredBills.sumOf { it.grandTotalPaise } }

    val csvExportLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("text/csv")
    ) { uri ->
        if (uri != null) {
            coroutineScope.launch {
                val csv = onBuildCsv(filteredBills)
                val result = BackupAndExportManager.writeTextToUri(context, uri, csv)
                if (result.isSuccess) {
                    onShowToast(strings.csvExportedToast(filteredBills.size))
                } else {
                    onShowToast(result.exceptionOrNull()?.message ?: "Export failed")
                }
            }
        }
    }

    fun pickDate() {
        val cal = Calendar.getInstance()
        DatePickerDialog(
            context,
            { _, year, month, dayOfMonth ->
                dateFilter = String.format(Locale.US, "%04d-%02d-%02d", year, month + 1, dayOfMonth)
            },
            cal.get(Calendar.YEAR),
            cal.get(Calendar.MONTH),
            cal.get(Calendar.DAY_OF_MONTH)
        ).show()
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        Surface(
            color = androidx.compose.ui.graphics.Color.White,
            shape = RoundedCornerShape(18.dp),
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 14.dp, end = 14.dp, top = 12.dp)
                .border(1.dp, androidx.compose.ui.graphics.Color(0xFFD5E0DA), RoundedCornerShape(18.dp))
        ) {
            Column(modifier = Modifier.padding(14.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(
                            modifier = Modifier
                                .width(4.dp)
                                .height(26.dp)
                                .background(
                                    androidx.compose.ui.graphics.Color(0xFF723CC9),
                                    RoundedCornerShape(4.dp)
                                )
                        )
                        Spacer(Modifier.width(8.dp))
                        Column {
                            Text(
                                text = strings.billHistoryTitle,
                                style = MaterialTheme.typography.titleLarge,
                                fontWeight = FontWeight.ExtraBold
                            )
                            Text(
                                text = strings.historySummary(filteredBills.size, formatRupees(totalFilteredPaise)),
                                style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMono),
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                    com.example.ui.components.Button3D(
                        text = dateFilter?.let { formatDateKeyDisplay(it) } ?: strings.dateButton,
                        icon = Icons.Outlined.CalendarToday,
                        palette = com.example.ui.components.TactilePalettes.Plum,
                        height = 38.dp,
                        depth = 3.dp,
                        cornerRadius = 11.dp,
                        onClick = ::pickDate,
                        modifier = Modifier.width(if (dateFilter != null) 144.dp else 108.dp),
                        testTag = "history_pick_date_button"
                    )
                }

                Spacer(Modifier.height(10.dp))

            OutlinedTextField(
                value = searchQuery,
                onValueChange = { searchQuery = it },
                placeholder = { Text(strings.searchHistoryHint) },
                leadingIcon = { Icon(Icons.Outlined.Search, contentDescription = null) },
                trailingIcon = {
                    if (searchQuery.isNotEmpty()) {
                        IconButton(onClick = { searchQuery = "" }) {
                            Icon(Icons.Outlined.Close, contentDescription = strings.clearSearch)
                        }
                    }
                },
                singleLine = true,
                shape = RoundedCornerShape(14.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedContainerColor = MaterialTheme.colorScheme.surfaceContainerLow,
                    unfocusedContainerColor = MaterialTheme.colorScheme.surfaceContainerLow,
                    unfocusedBorderColor = MaterialTheme.colorScheme.outlineVariant
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("history_search_input")
            )

            Spacer(Modifier.height(8.dp))

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                FilterChip(
                    selected = methodFilter == null,
                    onClick = { methodFilter = null },
                    label = { Text(strings.all) },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = MaterialTheme.colorScheme.primaryContainer
                    )
                )
                FilterChip(
                    selected = methodFilter == PaymentMethod.CASH,
                    onClick = { methodFilter = PaymentMethod.CASH },
                    label = { Text(strings.cash) },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = MaterialTheme.colorScheme.primaryContainer
                    )
                )
                FilterChip(
                    selected = methodFilter == PaymentMethod.UPI,
                    onClick = { methodFilter = PaymentMethod.UPI },
                    label = { Text(strings.upi) },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = MaterialTheme.colorScheme.tertiaryContainer
                    )
                )
                if (dateFilter != null) {
                    FilterChip(
                        selected = true,
                        onClick = { dateFilter = null },
                        label = { Text(strings.clearDate) },
                        trailingIcon = {
                            Icon(Icons.Outlined.Close, contentDescription = null, modifier = Modifier.size(14.dp))
                        }
                    )
                }
            }

            Spacer(Modifier.height(8.dp))

            com.example.ui.components.Button3D(
                text = strings.exportExcelButton,
                icon = Icons.Outlined.TableChart,
                palette = com.example.ui.components.TactilePalettes.Emerald,
                enabled = filteredBills.isNotEmpty(),
                height = 40.dp,
                depth = 3.dp,
                cornerRadius = 11.dp,
                onClick = {
                    val tag = dateFilter ?: "history"
                    csvExportLauncher.launch("dinebill_bills_$tag.csv")
                },
                modifier = Modifier.fillMaxWidth(),
                testTag = "history_export_csv_button"
            )
            }
        }

        Spacer(Modifier.height(10.dp))

        if (filteredBills.isEmpty()) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(24.dp),
                contentAlignment = Alignment.Center
            ) {
                Surface(
                    color = Color.White,
                    shape = RoundedCornerShape(18.dp),
                    modifier = Modifier.border(1.dp, Color(0xFFD5E0DA), RoundedCornerShape(18.dp))
                ) {
                    Column(
                        modifier = Modifier.padding(28.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Icon(
                            Icons.Outlined.ReceiptLong,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(40.dp)
                        )
                        Spacer(Modifier.height(8.dp))
                        Text(
                            text = strings.noBillsFound,
                            style = MaterialTheme.typography.titleMedium
                        )
                        Text(
                            text = strings.historyEmptySubtitle,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        } else {
            LazyColumn(
                contentPadding = PaddingValues(start = 14.dp, end = 14.dp, top = 4.dp, bottom = 24.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                items(filteredBills, key = { it.id.ifEmpty { it.billCode } }) { bill ->
                    RecentBillRow(bill = bill, onClick = { onBillClick(bill) })
                }
            }
        }
    }
}
