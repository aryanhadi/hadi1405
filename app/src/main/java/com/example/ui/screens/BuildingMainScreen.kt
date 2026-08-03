package com.example.ui.screens

import android.content.Context
import android.content.Intent
import android.widget.Toast
import androidx.compose.animation.*
import androidx.compose.animation.core.*
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.data.model.BuildingExpense
import com.example.data.model.BuildingUnit
import com.example.data.model.Payment
import com.example.ui.theme.*
import com.example.ui.viewmodel.BuildingViewModel
import java.text.NumberFormat
import java.util.Calendar
import java.util.Locale

// --- Jalali Date Helpers ---

fun getJalaliDateString(): String {
    val calendar = Calendar.getInstance()
    val gYear = calendar.get(Calendar.YEAR)
    val gMonth = calendar.get(Calendar.MONTH) + 1
    val gDay = calendar.get(Calendar.DAY_OF_MONTH)
    return gregorianToJalali(gYear, gMonth, gDay)
}

fun gregorianToJalali(gYear: Int, gMonth: Int, gDay: Int): String {
    val gDaysInMonth = intArrayOf(0, 31, 28, 31, 30, 31, 30, 31, 31, 30, 31, 30, 31)
    val jDaysInMonth = intArrayOf(0, 31, 31, 31, 31, 31, 31, 30, 30, 30, 30, 30, 29)
    
    var gy = gYear - 1600
    var gm = gMonth - 1
    var gd = gDay - 1
    
    var gDayNo = 365 * gy + (gy + 4) / 4 - (gy + 100) / 100 + (gy + 400) / 400
    for (i in 0 until gm) {
        gDayNo += gDaysInMonth[i + 1]
    }
    if (gm > 1 && ((gy % 4 == 0 && gy % 100 != 0) || (gy % 400 == 0))) {
        gDayNo++
    }
    gDayNo += gd
    
    var jDayNo = gDayNo - 79
    val jNp = jDayNo / 12053
    jDayNo %= 12053
    
    var jy = 979 + 33 * jNp + 4 * (jDayNo / 1461)
    jDayNo %= 1461
    
    if (jDayNo >= 366) {
        jy += (jDayNo - 1) / 365
        jDayNo = (jDayNo - 1) % 365
    }
    
    var jm = 0
    var jd = 0
    for (i in 0..11) {
        if (jDayNo < jDaysInMonth[i + 1]) {
            jm = i + 1
            jd = jDayNo + 1
            break
        }
        jDayNo -= jDaysInMonth[i + 1]
    }
    
    val yStr = jy.toString()
    val mStr = if (jm < 10) "0$jm" else jm.toString()
    val dStr = if (jd < 10) "0$jd" else jd.toString()
    
    return "$yStr/$mStr/$dStr"
}

fun getJalaliMonthName(jalaliDate: String): String {
    val parts = jalaliDate.split("/")
    if (parts.size >= 2) {
        val month = parts[1].toIntOrNull() ?: 1
        val months = arrayOf(
            "فروردین", "اردیبهشت", "خرداد",
            "تیر", "مرداد", "شهریور",
            "مهر", "آبان", "آذر",
            "دی", "بهمن", "اسفند"
        )
        val year = parts[0]
        if (month in 1..12) {
            return "${months[month - 1]} $year"
        }
    }
    return "تیر ۱۴۰۵"
}

// Format numbers nicely in Tomans
fun formatCurrency(amount: Long): String {
    val formatter = NumberFormat.getNumberInstance(Locale.US)
    return "${formatter.format(amount)} تومان"
}

fun toPersianDigits(text: String): String {
    return text.replace('0', '۰')
        .replace('1', '۱')
        .replace('2', '۲')
        .replace('3', '۳')
        .replace('4', '۴')
        .replace('5', '۵')
        .replace('6', '۶')
        .replace('7', '۷')
        .replace('8', '۸')
        .replace('9', '۹')
}

fun formatCurrencyPersian(amount: Long): String {
    return toPersianDigits(formatCurrency(amount))
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BuildingMainScreen(
    viewModel: BuildingViewModel = viewModel()
) {
    // Force RTL local direction for Persian compatibility
    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
        val context = LocalContext.current
        val clipboardManager = LocalClipboardManager.current

        val units by viewModel.units.collectAsStateWithLifecycle()
        val payments by viewModel.payments.collectAsStateWithLifecycle()
        val expenses by viewModel.expenses.collectAsStateWithLifecycle()

        var currentTab by remember { mutableStateOf(0) }
        val tabTitles = listOf("داشبورد", "واحدها", "پرداخت‌ها", "هزینه‌ها")
        val tabIcons = listOf(
            Icons.Default.Dashboard,
            Icons.Default.HomeWork,
            Icons.Default.Paid,
            Icons.Default.ReceiptLong
        )

        // Dialog forms visible states
        var showAddUnitDialog by remember { mutableStateOf(false) }
        var showAddPaymentDialog by remember { mutableStateOf(false) }
        var showAddExpenseDialog by remember { mutableStateOf(false) }

        // Edit state holders
        var editingUnit by remember { mutableStateOf<BuildingUnit?>(null) }

        // Calculated stats
        val totalIncome = payments.sumOf { it.amount }
        val totalExpenses = expenses.sumOf { it.amount }
        val buildingBalance = totalIncome - totalExpenses

        val totalArea = units.sumOf { it.areaSize }
        val totalResidents = units.sumOf { it.residentCount }

        Scaffold(
            topBar = {
                LargeTopAppBar(
                    title = {
                        Column {
                            Text(
                                text = "مدیریت ساختمان آفتاب",
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onPrimaryContainer
                            )
                            Text(
                                text = toPersianDigits("صندوق مالی و شارژ ساختمان • امروز ${getJalaliDateString()}"),
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.8f)
                            )
                        }
                    },
                    colors = TopAppBarDefaults.largeTopAppBarColors(
                        containerColor = MaterialTheme.colorScheme.primaryContainer,
                        titleContentColor = MaterialTheme.colorScheme.onPrimaryContainer
                    ),
                    actions = {
                        IconButton(onClick = {
                            Toast.makeText(context, "سیستم مدیریت آفلاین و ایمن است.", Toast.LENGTH_SHORT).show()
                        }) {
                            Icon(
                                imageVector = Icons.Default.CloudQueue,
                                contentDescription = "وضعیت اتصال",
                                tint = MaterialTheme.colorScheme.primary
                            )
                        }
                    }
                )
            },
            bottomBar = {
                NavigationBar(
                    containerColor = MaterialTheme.colorScheme.surface,
                    tonalElevation = 8.dp
                ) {
                    tabTitles.forEachIndexed { index, title ->
                        NavigationBarItem(
                            selected = currentTab == index,
                            onClick = { currentTab = index },
                            icon = {
                                Icon(
                                    imageVector = if (currentTab == index) tabIcons[index] else tabIcons[index],
                                    contentDescription = title
                                )
                            },
                            label = {
                                Text(
                                    text = title,
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = if (currentTab == index) FontWeight.Bold else FontWeight.Normal
                                )
                            },
                            alwaysShowLabel = true,
                            colors = NavigationBarItemDefaults.colors(
                                selectedIconColor = MaterialTheme.colorScheme.primary,
                                selectedTextColor = MaterialTheme.colorScheme.primary,
                                indicatorColor = MaterialTheme.colorScheme.primaryContainer
                            ),
                            modifier = Modifier.testTag("tab_$index")
                        )
                    }
                }
            },
            floatingActionButton = {
                // Dynamic FAB action depending on tab
                when (currentTab) {
                    1 -> {
                        ExtendedFloatingActionButton(
                            onClick = { showAddUnitDialog = true },
                            icon = { Icon(Icons.Default.Add, "افزودن واحد") },
                            text = { Text("افزودن واحد") },
                            containerColor = MaterialTheme.colorScheme.primary,
                            contentColor = Color.White,
                            modifier = Modifier.testTag("add_unit_fab")
                        )
                    }
                    2 -> {
                        ExtendedFloatingActionButton(
                            onClick = {
                                if (units.isEmpty()) {
                                    Toast.makeText(context, "ابتدا باید واحدی اضافه کنید.", Toast.LENGTH_SHORT).show()
                                } else {
                                    showAddPaymentDialog = true
                                }
                            },
                            icon = { Icon(Icons.Default.Paid, "ثبت پرداخت") },
                            text = { Text("ثبت پرداخت") },
                            containerColor = ColorSuccess,
                            contentColor = Color.White,
                            modifier = Modifier.testTag("add_payment_fab")
                        )
                    }
                    3 -> {
                        ExtendedFloatingActionButton(
                            onClick = { showAddExpenseDialog = true },
                            icon = { Icon(Icons.Default.ReceiptLong, "ثبت هزینه") },
                            text = { Text("ثبت هزینه") },
                            containerColor = ColorError,
                            contentColor = Color.White,
                            modifier = Modifier.testTag("add_expense_fab")
                        )
                    }
                }
            }
        ) { innerPadding ->
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
                    .background(MaterialTheme.colorScheme.background)
            ) {
                // Tab screens switcher
                AnimatedContent(
                    targetState = currentTab,
                    transitionSpec = {
                        slideInHorizontally { width -> if (targetState > initialState) width else -width } + fadeIn() togetherWith
                        slideOutHorizontally { width -> if (targetState > initialState) -width else width } + fadeOut()
                    },
                    label = "tab_transition"
                ) { targetTab ->
                    when (targetTab) {
                        0 -> DashboardTab(
                            totalIncome = totalIncome,
                            totalExpenses = totalExpenses,
                            buildingBalance = buildingBalance,
                            totalArea = totalArea,
                            totalResidents = totalResidents,
                            unitsCount = units.size,
                            payments = payments,
                            expenses = expenses,
                            onQuickPaymentClick = { showAddPaymentDialog = true },
                            onQuickExpenseClick = { showAddExpenseDialog = true }
                        )
                        1 -> UnitsTab(
                            units = units,
                            payments = payments,
                            onEditUnit = {
                                editingUnit = it
                                showAddUnitDialog = true
                            },
                            onDeleteUnit = { viewModel.deleteUnit(it) },
                            onShareReminder = { unit ->
                                val text = """
                                🏢 *یادآور پرداخت شارژ ساختمان آفتاب*

                                جناب آقای/خانم *${unit.residentName}* (ساکن واحد ${toPersianDigits(unit.unitNumber)})
                                بدین وسیله به استحضار می‌رساند شارژ ماهیانه مقرر شده برای واحد شما مبلغ *${formatCurrencyPersian(unit.monthlyChargeAmount)}* می‌باشد.

                                💰 کل دریافتی‌های صندوق تا این لحظه: ${formatCurrencyPersian(totalIncome)}
                                🔧 کل مخارج انجام شده ساختمان: ${formatCurrencyPersian(totalExpenses)}
                                ⚖️ تراز فعلی صندوق ساختمان: ${formatCurrencyPersian(buildingBalance)}

                                خواهشمند است جهت تأمین هزینه‌های عمومی ساختمان نسبت به واریز شارژ دوره اقدام فرمایید.
                                _باتشکر از همکاری شما - مدیریت ساختمان_
                                """.trimIndent()
                                
                                clipboardManager.setText(AnnotatedString(text))
                                Toast.makeText(context, "متن یادآور در حافظه کپی شد!", Toast.LENGTH_SHORT).show()

                                // Share option
                                try {
                                    val shareIntent = Intent(Intent.ACTION_SEND).apply {
                                        type = "text/plain"
                                        putExtra(Intent.EXTRA_TEXT, text)
                                    }
                                    context.startActivity(Intent.createChooser(shareIntent, "ارسال یادآور از طریق:"))
                                } catch (e: Exception) {
                                    // Fallback to clipboard
                                }
                            }
                        )
                        2 -> PaymentsTab(
                            payments = payments,
                            onDeletePayment = { viewModel.deletePayment(it) }
                        )
                        3 -> ExpensesTab(
                            expenses = expenses,
                            onDeleteExpense = { viewModel.deleteExpense(it) }
                        )
                    }
                }

                // Dialog: Add/Edit Unit
                if (showAddUnitDialog) {
                    AddEditUnitDialog(
                        unit = editingUnit,
                        onDismiss = {
                            showAddUnitDialog = false
                            editingUnit = null
                        },
                        onConfirm = { unitNo, name, phone, count, size, amount ->
                            viewModel.saveUnit(
                                id = editingUnit?.id ?: 0,
                                unitNumber = unitNo,
                                residentName = name,
                                phoneNumber = phone,
                                residentCount = count,
                                areaSize = size,
                                monthlyChargeAmount = amount
                            )
                            showAddUnitDialog = false
                            editingUnit = null
                            Toast.makeText(context, "واحد با موفقیت ذخیره شد.", Toast.LENGTH_SHORT).show()
                        }
                    )
                }

                // Dialog: Add Payment
                if (showAddPaymentDialog) {
                    AddPaymentDialog(
                        units = units,
                        onDismiss = { showAddPaymentDialog = false },
                        onConfirm = { unitId, unitLabel, amount, date, period, tracking, desc ->
                            viewModel.savePayment(
                                unitId = unitId,
                                unitName = unitLabel,
                                amount = amount,
                                date = date,
                                period = period,
                                trackingCode = tracking,
                                description = desc
                            )
                            showAddPaymentDialog = false
                            Toast.makeText(context, "پرداخت شارژ با موفقیت ثبت شد.", Toast.LENGTH_SHORT).show()
                        }
                    )
                }

                // Dialog: Add Expense
                if (showAddExpenseDialog) {
                    AddExpenseDialog(
                        onDismiss = { showAddExpenseDialog = false },
                        onConfirm = { title, amount, date, category, desc ->
                            viewModel.saveExpense(
                                title = title,
                                amount = amount,
                                date = date,
                                category = category,
                                description = desc
                            )
                            showAddExpenseDialog = false
                            Toast.makeText(context, "هزینه ساختمان با موفقیت ثبت شد.", Toast.LENGTH_SHORT).show()
                        }
                    )
                }
            }
        }
    }
}

// --- TAB COMPONENTS ---

@Composable
fun DashboardTab(
    totalIncome: Long,
    totalExpenses: Long,
    buildingBalance: Long,
    totalArea: Double,
    totalResidents: Int,
    unitsCount: Int,
    payments: List<Payment>,
    expenses: List<BuildingExpense>,
    onQuickPaymentClick: () -> Unit,
    onQuickExpenseClick: () -> Unit
) {
    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // Hero Financial Card matching the Vibrant Palette spec (Material You style)
        item {
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("hero_financial_card"),
                shape = RoundedCornerShape(28.dp),
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.primaryContainer,
                    contentColor = MaterialTheme.colorScheme.onPrimaryContainer
                ),
                elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(24.dp),
                    verticalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "تراز صندوق مالی ساختمان",
                            color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.8f),
                            style = MaterialTheme.typography.titleMedium
                        )
                        Icon(
                            imageVector = Icons.Default.AccountBalanceWallet,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onPrimaryContainer
                        )
                    }

                    Text(
                        text = formatCurrencyPersian(buildingBalance),
                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                        style = MaterialTheme.typography.headlineLarge,
                        fontWeight = FontWeight.Black
                    )

                    HorizontalDivider(color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.15f))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column {
                            Text(
                                text = "کل دریافتی (شارژ)",
                                color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.7f),
                                style = MaterialTheme.typography.labelMedium
                            )
                            Text(
                                text = formatCurrencyPersian(totalIncome),
                                color = MaterialTheme.colorScheme.onPrimaryContainer,
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold
                            )
                        }

                        Column(horizontalAlignment = Alignment.End) {
                            Text(
                                text = "کل هزینه‌ها",
                                color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.7f),
                                style = MaterialTheme.typography.labelMedium
                            )
                            Text(
                                text = formatCurrencyPersian(totalExpenses),
                                color = MaterialTheme.colorScheme.onPrimaryContainer,
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }
            }
        }

        // Quick Stats row
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                StatItemCard(
                    modifier = Modifier.weight(1f),
                    title = "تعداد واحدها",
                    value = toPersianDigits(unitsCount.toString()),
                    icon = Icons.Default.HomeWork,
                    iconTint = MaterialTheme.colorScheme.primary
                )
                StatItemCard(
                    modifier = Modifier.weight(1f),
                    title = "کل ساکنین",
                    value = toPersianDigits(totalResidents.toString()),
                    icon = Icons.Default.People,
                    iconTint = ColorInfo
                )
                StatItemCard(
                    modifier = Modifier.weight(1f),
                    title = "متراژ کلی (m²)",
                    value = toPersianDigits(totalArea.toInt().toString()),
                    icon = Icons.Default.AspectRatio,
                    iconTint = ColorWarning
                )
            }
        }

        // Custom Canvas Financial Chart
        item {
            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                shape = RoundedCornerShape(20.dp),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text(
                        text = "نمودار مقایسه‌ای مالی",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "مقایسه درآمد حاصل از شارژ در برابر مخارج انجام‌شده برای نگهداری ساختمان.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f)
                    )

                    Spacer(modifier = Modifier.height(8.dp))

                    // Draw our bar chart
                    val emeraldColor = ColorSuccess
                    val redColor = ColorError
                    val outlineColor = MaterialTheme.colorScheme.outlineVariant

                    Canvas(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(140.dp)
                    ) {
                        val width = size.width
                        val height = size.height

                        // Grid lines
                        val gridCount = 4
                        for (i in 0..gridCount) {
                            val y = height * i / gridCount
                            drawLine(
                                color = outlineColor.copy(alpha = 0.5f),
                                start = Offset(0f, y),
                                end = Offset(width, y),
                                strokeWidth = 1.dp.toPx(),
                                pathEffect = PathEffect.dashPathEffect(floatArrayOf(10f, 10f), 0f)
                            )
                        }

                        // Calculate relative heights
                        val maxVal = maxOf(totalIncome, totalExpenses, 100000L).toFloat()
                        val incomeHeight = (totalIncome.toFloat() / maxVal) * (height - 30.dp.toPx())
                        val expenseHeight = (totalExpenses.toFloat() / maxVal) * (height - 30.dp.toPx())

                        val barWidth = 65.dp.toPx()
                        val spacing = 35.dp.toPx()

                        // Draw Income Bar (Emerald)
                        val incomeX = (width / 2f) - barWidth - (spacing / 2f)
                        drawRoundRect(
                            color = emeraldColor,
                            topLeft = Offset(incomeX, height - incomeHeight - 15.dp.toPx()),
                            size = Size(barWidth, incomeHeight),
                            cornerRadius = CornerRadius(8.dp.toPx(), 8.dp.toPx())
                        )

                        // Draw Expense Bar (Red)
                        val expenseX = (width / 2f) + (spacing / 2f)
                        drawRoundRect(
                            color = redColor,
                            topLeft = Offset(expenseX, height - expenseHeight - 15.dp.toPx()),
                            size = Size(barWidth, expenseHeight),
                            cornerRadius = CornerRadius(8.dp.toPx(), 8.dp.toPx())
                        )
                    }

                    // Chart Legend
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.Center,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .size(12.dp)
                                .clip(CircleShape)
                                .background(ColorSuccess)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("دریافتی شارژ", style = MaterialTheme.typography.labelSmall)
                        Spacer(modifier = Modifier.width(24.dp))
                        Box(
                            modifier = Modifier
                                .size(12.dp)
                                .clip(CircleShape)
                                .background(ColorError)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("مخارج ساختمان", style = MaterialTheme.typography.labelSmall)
                    }
                }
            }
        }

        // Quick Actions & Latest Operations
        item {
            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)),
                shape = RoundedCornerShape(16.dp)
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text(
                        text = "عملیات سریع صندوق مالی",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Button(
                            onClick = onQuickPaymentClick,
                            modifier = Modifier.weight(1f),
                            colors = ButtonDefaults.buttonColors(containerColor = ColorSuccess),
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Icon(Icons.Default.Add, contentDescription = null)
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("دریافت شارژ")
                        }

                        Button(
                            onClick = onQuickExpenseClick,
                            modifier = Modifier.weight(1f),
                            colors = ButtonDefaults.buttonColors(containerColor = ColorError),
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Icon(Icons.Default.Add, contentDescription = null)
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("ثبت هزینه")
                        }
                    }
                }
            }
        }

        // Recent transactions teaser
        item {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = "آخرین تراکنش‌های ثبت‌شده",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.padding(horizontal = 4.dp)
                )

                if (payments.isEmpty() && expenses.isEmpty()) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(24.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = "هیچ تراکنشی هنوز ثبت نشده است.",
                            color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.5f),
                            style = MaterialTheme.typography.bodyMedium
                        )
                    }
                } else {
                    // Take top 3 of combined activities sorted by date (mock or simple slice)
                    val activities = mutableListOf<ActivityItem>()
                    payments.take(3).forEach {
                        activities.add(ActivityItem(title = it.unitName, subtitle = it.period, amount = it.amount, isIncome = true, date = it.date))
                    }
                    expenses.take(3).forEach {
                        activities.add(ActivityItem(title = it.title, subtitle = it.category, amount = it.amount, isIncome = false, date = it.date))
                    }
                    activities.sortByDescending { it.date }

                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        activities.take(3).forEach { act ->
                            RecentActivityRow(act)
                        }
                    }
                }
            }
        }
    }
}

data class ActivityItem(
    val title: String,
    val subtitle: String,
    val amount: Long,
    val isIncome: Boolean,
    val date: String
)

@Composable
fun RecentActivityRow(item: ActivityItem) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        shape = RoundedCornerShape(12.dp),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(40.dp)
                        .clip(CircleShape)
                        .background(
                            if (item.isIncome) ColorSuccess.copy(alpha = 0.15f)
                            else ColorError.copy(alpha = 0.15f)
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = if (item.isIncome) Icons.Default.ArrowDownward else Icons.Default.ArrowUpward,
                        contentDescription = null,
                        tint = if (item.isIncome) ColorSuccess else ColorError,
                        modifier = Modifier.size(18.dp)
                    )
                }

                Column {
                    Text(
                        text = item.title,
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = "${item.subtitle} • ${toPersianDigits(item.date)}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.5f)
                    )
                }
            }

            Text(
                text = "${if (item.isIncome) "+" else "-"}${formatCurrencyPersian(item.amount)}",
                color = if (item.isIncome) ColorSuccess else ColorError,
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.Bold
            )
        }
    }
}

@Composable
fun StatItemCard(
    modifier: Modifier = Modifier,
    title: String,
    value: String,
    icon: ImageVector,
    iconTint: Color
) {
    Card(
        modifier = modifier,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        shape = RoundedCornerShape(16.dp),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Box(
                modifier = Modifier
                    .size(36.dp)
                    .clip(CircleShape)
                    .background(iconTint.copy(alpha = 0.1f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = iconTint,
                    modifier = Modifier.size(18.dp)
                )
            }
            Text(
                text = title,
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f),
                textAlign = TextAlign.Center
            )
            Text(
                text = value,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                textAlign = TextAlign.Center
            )
        }
    }
}

@Composable
fun UnitsTab(
    units: List<BuildingUnit>,
    payments: List<Payment>,
    onEditUnit: (BuildingUnit) -> Unit,
    onDeleteUnit: (BuildingUnit) -> Unit,
    onShareReminder: (BuildingUnit) -> Unit
) {
    if (units.isEmpty()) {
        EmptyStateView(
            title = "هنوز واحدی ثبت نشده است",
            description = "برای مدیریت هزینه‌ها و دریافت شارژ، ابتدا واحدهای ساختمان خود را ثبت کنید.",
            icon = Icons.Default.HomeWork
        )
    } else {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            items(units) { unit ->
                val unitPayments = payments.filter { it.unitId == unit.id }
                val totalPaid = unitPayments.sumOf { it.amount }

                UnitItemCard(
                    unit = unit,
                    totalPaid = totalPaid,
                    onEdit = { onEditUnit(unit) },
                    onDelete = { onDeleteUnit(unit) },
                    onShare = { onShareReminder(unit) }
                )
            }
            item { Spacer(modifier = Modifier.height(72.dp)) }
        }
    }
}

@Composable
fun UnitItemCard(
    unit: BuildingUnit,
    totalPaid: Long,
    onEdit: () -> Unit,
    onDelete: () -> Unit,
    onShare: () -> Unit
) {
    var expanded by remember { mutableStateOf(false) }

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("unit_card_${unit.unitNumber}"),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        shape = RoundedCornerShape(16.dp),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(44.dp)
                            .clip(CircleShape)
                            .background(MaterialTheme.colorScheme.primaryContainer),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = toPersianDigits(unit.unitNumber),
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }

                    Column {
                        Text(
                            text = unit.residentName,
                            style = MaterialTheme.typography.bodyLarge,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = toPersianDigits("تعداد ساکنین: ${unit.residentCount} نفر • متراژ: ${unit.areaSize.toInt()} متر"),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.5f)
                        )
                    }
                }

                Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    IconButton(onClick = onShare) {
                        Icon(
                            imageVector = Icons.Default.Share,
                            contentDescription = "اشتراک گذاری یادآور و صورت‌حساب",
                            tint = MaterialTheme.colorScheme.primary
                        )
                    }
                    IconButton(onClick = { expanded = !expanded }) {
                        Icon(
                            imageVector = if (expanded) Icons.Default.ExpandLess else Icons.Default.ExpandMore,
                            contentDescription = "جزئیات بیشتر"
                        )
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(
                        text = "شارژ ماهیانه مقرر:",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f)
                    )
                    Text(
                        text = formatCurrencyPersian(unit.monthlyChargeAmount),
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary
                    )
                }

                Column(horizontalAlignment = Alignment.End) {
                    Text(
                        text = "کل شارژ پرداختی:",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f)
                    )
                    Text(
                        text = formatCurrencyPersian(totalPaid),
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.Bold,
                        color = ColorSuccess
                    )
                }
            }

            AnimatedVisibility(visible = expanded) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 8.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = toPersianDigits("تلفن همراه ساکن: ${if (unit.phoneNumber.isNotEmpty()) unit.phoneNumber else "ثبت نشده"}"),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.7f)
                        )
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.End,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        TextButton(
                            onClick = onDelete,
                            colors = ButtonDefaults.textButtonColors(contentColor = ColorError)
                        ) {
                            Icon(Icons.Default.Delete, contentDescription = "حذف واحد", modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("حذف واحد")
                        }

                        Spacer(modifier = Modifier.width(8.dp))

                        Button(
                            onClick = onEdit,
                            colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.secondaryContainer, contentColor = MaterialTheme.colorScheme.onSecondaryContainer),
                            shape = RoundedCornerShape(8.dp)
                        ) {
                            Icon(Icons.Default.Edit, contentDescription = "ویرایش", modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("ویرایش اطلاعات")
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun PaymentsTab(
    payments: List<Payment>,
    onDeletePayment: (Payment) -> Unit
) {
    if (payments.isEmpty()) {
        EmptyStateView(
            title = "هنوز هیچ پرداختی ثبت نشده است",
            description = "می‌توانید با استفاده از دکمه ثبت پرداخت، مبالغ دریافتی از ساکنین را ذخیره کنید.",
            icon = Icons.Default.Paid
        )
    } else {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            items(payments) { payment ->
                PaymentItemRow(payment = payment, onDelete = { onDeletePayment(payment) })
            }
            item { Spacer(modifier = Modifier.height(72.dp)) }
        }
    }
}

@Composable
fun PaymentItemRow(
    payment: Payment,
    onDelete: () -> Unit
) {
    var showDeleteConfirm by remember { mutableStateOf(false) }

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("payment_card_${payment.id}"),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        shape = RoundedCornerShape(16.dp),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(36.dp)
                            .clip(CircleShape)
                            .background(ColorSuccess.copy(alpha = 0.1f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Default.CheckCircle,
                            contentDescription = null,
                            tint = ColorSuccess,
                            modifier = Modifier.size(20.dp)
                        )
                    }

                    Column {
                        Text(
                            text = payment.unitName,
                            style = MaterialTheme.typography.bodyLarge,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = toPersianDigits("دوره شارژ: ${payment.period} • تاریخ: ${payment.date}"),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.5f)
                        )
                    }
                }

                IconButton(onClick = { showDeleteConfirm = true }) {
                    Icon(
                        imageVector = Icons.Default.Delete,
                        contentDescription = "حذف پرداخت",
                        tint = ColorError.copy(alpha = 0.7f)
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(
                        text = "مبلغ دریافتی:",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.5f)
                    )
                    Text(
                        text = formatCurrencyPersian(payment.amount),
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = ColorSuccess
                    )
                }

                if (payment.trackingCode.isNotEmpty()) {
                    Column(horizontalAlignment = Alignment.End) {
                        Text(
                            text = "کد رهگیری تراکنش:",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.5f)
                        )
                        Text(
                            text = toPersianDigits(payment.trackingCode),
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }
            }

            if (payment.description.isNotEmpty()) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(8.dp))
                        .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f))
                        .padding(8.dp)
                ) {
                    Text(
                        text = payment.description,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.7f)
                    )
                }
            }
        }
    }

    if (showDeleteConfirm) {
        AlertDialog(
            onDismissRequest = { showDeleteConfirm = false },
            title = { Text("حذف تراکنش پرداخت") },
            text = { Text("آیا مطمئن هستید که می‌خواهید این فیش پرداخت به مبلغ ${formatCurrencyPersian(payment.amount)} را حذف کنید؟") },
            confirmButton = {
                TextButton(
                    onClick = {
                        onDelete()
                        showDeleteConfirm = false
                    },
                    colors = ButtonDefaults.textButtonColors(contentColor = ColorError)
                ) {
                    Text("بله، حذف شود")
                }
            },
            dismissButton = {
                TextButton(onClick = { showDeleteConfirm = false }) {
                    Text("انصراف")
                }
            }
        )
    }
}

@Composable
fun ExpensesTab(
    expenses: List<BuildingExpense>,
    onDeleteExpense: (BuildingExpense) -> Unit
) {
    if (expenses.isEmpty()) {
        EmptyStateView(
            title = "مخارجی ثبت نشده است",
            description = "هر زمان برای تعمیرات، قبوض مشاعات یا سرایداری هزینه‌ای پرداخت شد، آن را ثبت کنید.",
            icon = Icons.Default.ReceiptLong
        )
    } else {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            items(expenses) { expense ->
                ExpenseItemRow(expense = expense, onDelete = { onDeleteExpense(expense) })
            }
            item { Spacer(modifier = Modifier.height(72.dp)) }
        }
    }
}

@Composable
fun ExpenseItemRow(
    expense: BuildingExpense,
    onDelete: () -> Unit
) {
    var showDeleteConfirm by remember { mutableStateOf(false) }

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("expense_card_${expense.id}"),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        shape = RoundedCornerShape(16.dp),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(36.dp)
                            .clip(CircleShape)
                            .background(ColorError.copy(alpha = 0.1f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Default.MonetizationOn,
                            contentDescription = null,
                            tint = ColorError,
                            modifier = Modifier.size(20.dp)
                        )
                    }

                    Column {
                        Text(
                            text = expense.title,
                            style = MaterialTheme.typography.bodyLarge,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = toPersianDigits("دسته‌بندی: ${expense.category} • تاریخ: ${expense.date}"),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.5f)
                        )
                    }
                }

                IconButton(onClick = { showDeleteConfirm = true }) {
                    Icon(
                        imageVector = Icons.Default.Delete,
                        contentDescription = "حذف هزینه",
                        tint = ColorError.copy(alpha = 0.7f)
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(
                        text = "مبلغ پرداختی هزینه:",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.5f)
                    )
                    Text(
                        text = formatCurrencyPersian(expense.amount),
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = ColorError
                    )
                }
            }

            if (expense.description.isNotEmpty()) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(8.dp))
                        .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f))
                        .padding(8.dp)
                ) {
                    Text(
                        text = expense.description,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.7f)
                    )
                }
            }
        }
    }

    if (showDeleteConfirm) {
        AlertDialog(
            onDismissRequest = { showDeleteConfirm = false },
            title = { Text("حذف تراکنش هزینه") },
            text = { Text("آیا مطمئن هستید که می‌خواهید سند هزینه مربوط به «${expense.title}» را حذف کنید؟") },
            confirmButton = {
                TextButton(
                    onClick = {
                        onDelete()
                        showDeleteConfirm = false
                    },
                    colors = ButtonDefaults.textButtonColors(contentColor = ColorError)
                ) {
                    Text("بله، حذف شود")
                }
            },
            dismissButton = {
                TextButton(onClick = { showDeleteConfirm = false }) {
                    Text("انصراف")
                }
            }
        )
    }
}

@Composable
fun EmptyStateView(
    title: String,
    description: String,
    icon: ImageVector
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Box(
            modifier = Modifier
                .size(72.dp)
                .clip(CircleShape)
                .background(MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.4f)),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(36.dp)
            )
        }
        Spacer(modifier = Modifier.height(16.dp))
        Text(
            text = title,
            style = MaterialTheme.typography.titleLarge,
            fontWeight = FontWeight.Bold,
            textAlign = TextAlign.Center
        )
        Spacer(modifier = Modifier.height(8.dp))
        Text(
            text = description,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f),
            textAlign = TextAlign.Center
        )
    }
}

// --- FORMS & DIALOG COMPONENTS ---

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AddEditUnitDialog(
    unit: BuildingUnit?,
    onDismiss: () -> Unit,
    onConfirm: (
        unitNumber: String,
        residentName: String,
        phoneNumber: String,
        residentCount: Int,
        areaSize: Double,
        monthlyCharge: Long
    ) -> Unit
) {
    var unitNumber by remember { mutableStateOf(unit?.unitNumber ?: "") }
    var residentName by remember { mutableStateOf(unit?.residentName ?: "") }
    var phoneNumber by remember { mutableStateOf(unit?.phoneNumber ?: "") }
    var residentCountText by remember { mutableStateOf(unit?.residentCount?.toString() ?: "1") }
    var areaSizeText by remember { mutableStateOf(unit?.areaSize?.toInt()?.toString() ?: "100") }
    var monthlyChargeText by remember { mutableStateOf(unit?.monthlyChargeAmount?.toString() ?: "500000") }

    var unitNumberError by remember { mutableStateOf(false) }
    var residentNameError by remember { mutableStateOf(false) }

    Dialog(onDismissRequest = onDismiss) {
        Card(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            shape = RoundedCornerShape(24.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            elevation = CardDefaults.cardElevation(defaultElevation = 8.dp)
        ) {
            Column(
                modifier = Modifier
                    .padding(24.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                Text(
                    text = if (unit == null) "افزودن واحد جدید ساختمان" else "ویرایش اطلاعات واحد",
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary
                )

                OutlinedTextField(
                    value = unitNumber,
                    onValueChange = {
                        unitNumber = it
                        unitNumberError = it.isBlank()
                    },
                    label = { Text("شماره واحد") },
                    isError = unitNumberError,
                    placeholder = { Text("مثلا: ۱") },
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("input_unit_number"),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Text),
                    singleLine = true
                )

                OutlinedTextField(
                    value = residentName,
                    onValueChange = {
                        residentName = it
                        residentNameError = it.isBlank()
                    },
                    label = { Text("نام ساکن / مالک") },
                    isError = residentNameError,
                    placeholder = { Text("مثلا: علی حسینی") },
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("input_resident_name"),
                    singleLine = true
                )

                OutlinedTextField(
                    value = phoneNumber,
                    onValueChange = { phoneNumber = it },
                    label = { Text("تلفن همراه (جهت پیامک)") },
                    placeholder = { Text("مثلا: 09121234567") },
                    modifier = Modifier.fillMaxWidth(),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                    singleLine = true
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    OutlinedTextField(
                        value = residentCountText,
                        onValueChange = { residentCountText = it },
                        label = { Text("ساکنین (نفر)") },
                        modifier = Modifier.weight(1f),
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true
                    )

                    OutlinedTextField(
                        value = areaSizeText,
                        onValueChange = { areaSizeText = it },
                        label = { Text("متراژ (m²)") },
                        modifier = Modifier.weight(1f),
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true
                    )
                }

                OutlinedTextField(
                    value = monthlyChargeText,
                    onValueChange = { monthlyChargeText = it },
                    label = { Text("شارژ مقرر ماهیانه (تومان)") },
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("input_monthly_charge"),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    TextButton(onClick = onDismiss) {
                        Text("انصراف")
                    }
                    Spacer(modifier = Modifier.width(12.dp))
                    Button(
                        onClick = {
                            if (unitNumber.isBlank()) {
                                unitNumberError = true
                                return@Button
                            }
                            if (residentName.isBlank()) {
                                residentNameError = true
                                return@Button
                            }

                            val count = residentCountText.toIntOrNull() ?: 1
                            val size = areaSizeText.toDoubleOrNull() ?: 100.0
                            val amount = monthlyChargeText.toLongOrNull() ?: 500000L

                            onConfirm(unitNumber, residentName, phoneNumber, count, size, amount)
                        },
                        modifier = Modifier.testTag("submit_unit_button")
                    ) {
                        Text("ذخیره واحد")
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AddPaymentDialog(
    units: List<BuildingUnit>,
    onDismiss: () -> Unit,
    onConfirm: (
        unitId: Int,
        unitLabel: String,
        amount: Long,
        date: String,
        period: String,
        trackingCode: String,
        description: String
    ) -> Unit
) {
    var selectedUnitIndex by remember { mutableStateOf(0) }
    val selectedUnit = if (units.isNotEmpty()) units[selectedUnitIndex] else null

    var amountText by remember { mutableStateOf(selectedUnit?.monthlyChargeAmount?.toString() ?: "500000") }
    var date by remember { mutableStateOf(getJalaliDateString()) }
    var period by remember { mutableStateOf(getJalaliMonthName(getJalaliDateString())) }
    var trackingCode by remember { mutableStateOf("") }
    var description by remember { mutableStateOf("") }

    var dropdownExpanded by remember { mutableStateOf(false) }

    // Synchronize charge amount when unit selection changes
    LaunchedEffect(selectedUnitIndex) {
        selectedUnit?.let {
            amountText = it.monthlyChargeAmount.toString()
        }
    }

    Dialog(onDismissRequest = onDismiss) {
        Card(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            shape = RoundedCornerShape(24.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            elevation = CardDefaults.cardElevation(defaultElevation = 8.dp)
        ) {
            Column(
                modifier = Modifier
                    .padding(24.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                Text(
                    text = "ثبت دریافتی و واریز شارژ",
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                    color = ColorSuccess
                )

                // Unit Selector Dropdown
                Box(modifier = Modifier.fillMaxWidth()) {
                    ExposedDropdownMenuBox(
                        expanded = dropdownExpanded,
                        onExpandedChange = { dropdownExpanded = !dropdownExpanded }
                    ) {
                        OutlinedTextField(
                            value = selectedUnit?.let { "واحد ${it.unitNumber} (${it.residentName})" } ?: "انتخاب واحد",
                            onValueChange = {},
                            readOnly = true,
                            label = { Text("انتخاب واحد ساکن") },
                            trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = dropdownExpanded) },
                            modifier = Modifier
                                .menuAnchor()
                                .fillMaxWidth()
                                .testTag("select_unit_dropdown")
                        )
                        ExposedDropdownMenu(
                            expanded = dropdownExpanded,
                            onDismissRequest = { dropdownExpanded = false }
                        ) {
                            units.forEachIndexed { index, unit ->
                                DropdownMenuItem(
                                    text = { Text("واحد ${unit.unitNumber} (${unit.residentName})") },
                                    onClick = {
                                        selectedUnitIndex = index
                                        dropdownExpanded = false
                                    },
                                    modifier = Modifier.testTag("dropdown_item_$index")
                                )
                            }
                        }
                    }
                }

                OutlinedTextField(
                    value = amountText,
                    onValueChange = { amountText = it },
                    label = { Text("مبلغ واریزی (تومان)") },
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("input_payment_amount"),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    OutlinedTextField(
                        value = date,
                        onValueChange = { date = it },
                        label = { Text("تاریخ پرداخت") },
                        modifier = Modifier.weight(1f),
                        singleLine = true
                    )

                    OutlinedTextField(
                        value = period,
                        onValueChange = { period = it },
                        label = { Text("دوره مربوط به") },
                        modifier = Modifier.weight(1f),
                        placeholder = { Text("مثلا: تیر ۱۴۰۵") },
                        singleLine = true
                    )
                }

                OutlinedTextField(
                    value = trackingCode,
                    onValueChange = { trackingCode = it },
                    label = { Text("کد رهگیری تراکنش / شماره فیش") },
                    placeholder = { Text("مثلا: 95829104") },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true
                )

                OutlinedTextField(
                    value = description,
                    onValueChange = { description = it },
                    label = { Text("توضیحات اختیاری") },
                    placeholder = { Text("توضیح واریز...") },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = false,
                    maxLines = 2
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    TextButton(onClick = onDismiss) {
                        Text("انصراف")
                    }
                    Spacer(modifier = Modifier.width(12.dp))
                    Button(
                        onClick = {
                            selectedUnit?.let {
                                val amt = amountText.toLongOrNull() ?: it.monthlyChargeAmount
                                onConfirm(
                                    it.id,
                                    "واحد ${it.unitNumber} (${it.residentName})",
                                    amt,
                                    date,
                                    period,
                                    trackingCode,
                                    description
                                )
                            }
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = ColorSuccess),
                        modifier = Modifier.testTag("submit_payment_button")
                    ) {
                        Text("ثبت واریز شارژ")
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AddExpenseDialog(
    onDismiss: () -> Unit,
    onConfirm: (
        title: String,
        amount: Long,
        date: String,
        category: String,
        description: String
    ) -> Unit
) {
    var title by remember { mutableStateOf("") }
    var amountText by remember { mutableStateOf("") }
    var date by remember { mutableStateOf(getJalaliDateString()) }
    var description by remember { mutableStateOf("") }

    val categories = listOf("قبوض عمومی", "تعمیرات و نگهداشت", "نظافت و سرایداری", "متفرقه")
    var selectedCategoryIndex by remember { mutableStateOf(0) }
    var dropdownExpanded by remember { mutableStateOf(false) }

    var titleError by remember { mutableStateOf(false) }
    var amountError by remember { mutableStateOf(false) }

    Dialog(onDismissRequest = onDismiss) {
        Card(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            shape = RoundedCornerShape(24.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            elevation = CardDefaults.cardElevation(defaultElevation = 8.dp)
        ) {
            Column(
                modifier = Modifier
                    .padding(24.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                Text(
                    text = "ثبت مخرجه و هزینه ساختمان",
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                    color = ColorError
                )

                OutlinedTextField(
                    value = title,
                    onValueChange = {
                        title = it
                        titleError = it.isBlank()
                    },
                    label = { Text("عنوان هزینه") },
                    isError = titleError,
                    placeholder = { Text("مثلا: تعمیر پمپ آب موتورخانه") },
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("input_expense_title"),
                    singleLine = true
                )

                OutlinedTextField(
                    value = amountText,
                    onValueChange = {
                        amountText = it
                        amountError = it.isBlank()
                    },
                    label = { Text("مبلغ هزینه پرداختی (تومان)") },
                    isError = amountError,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("input_expense_amount"),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    OutlinedTextField(
                        value = date,
                        onValueChange = { date = it },
                        label = { Text("تاریخ هزینه") },
                        modifier = Modifier.weight(1.2f),
                        singleLine = true
                    )

                    // Category dropdown
                    Box(modifier = Modifier.weight(1.5f)) {
                        ExposedDropdownMenuBox(
                            expanded = dropdownExpanded,
                            onExpandedChange = { dropdownExpanded = !dropdownExpanded }
                        ) {
                            OutlinedTextField(
                                value = categories[selectedCategoryIndex],
                                onValueChange = {},
                                readOnly = true,
                                label = { Text("دسته‌بندی") },
                                trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = dropdownExpanded) },
                                modifier = Modifier
                                    .menuAnchor()
                                    .fillMaxWidth()
                            )
                            ExposedDropdownMenu(
                                expanded = dropdownExpanded,
                                onDismissRequest = { dropdownExpanded = false }
                            ) {
                                categories.forEachIndexed { index, cat ->
                                    DropdownMenuItem(
                                        text = { Text(cat) },
                                        onClick = {
                                            selectedCategoryIndex = index
                                            dropdownExpanded = false
                                        }
                                    )
                                }
                            }
                        }
                    }
                }

                OutlinedTextField(
                    value = description,
                    onValueChange = { description = it },
                    label = { Text("شرح و جزئیات بیشتر") },
                    placeholder = { Text("توضیحات تکمیلی...") },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = false,
                    maxLines = 2
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    TextButton(onClick = onDismiss) {
                        Text("انصراف")
                    }
                    Spacer(modifier = Modifier.width(12.dp))
                    Button(
                        onClick = {
                            if (title.isBlank()) {
                                titleError = true
                                return@Button
                            }
                            val amt = amountText.toLongOrNull()
                            if (amt == null || amt <= 0) {
                                amountError = true
                                return@Button
                            }

                            onConfirm(title, amt, date, categories[selectedCategoryIndex], description)
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = ColorError),
                        modifier = Modifier.testTag("submit_expense_button")
                    ) {
                        Text("ثبت هزینه ساختمان")
                    }
                }
            }
        }
    }
}
