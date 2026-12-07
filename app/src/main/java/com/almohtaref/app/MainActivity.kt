package com.almohtaref.app

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.almohtaref.app.data.AppDatabase
import com.almohtaref.app.data.Customer
import com.almohtaref.app.data.CustomerRepository
import com.almohtaref.app.ui.theme.AlMohtarefTheme
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val repository = CustomerRepository(AppDatabase.getInstance(this).customerDao())
        setContent { AlMohtarefTheme { AlMohtarefApp(repository) } }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun AlMohtarefApp(repository: CustomerRepository) {
    var selectedScreen by remember { mutableStateOf("home") }
    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text("المحترف", fontWeight = FontWeight.Bold)
                        Text("إدارة مركز صيانة الأجهزة المنزلية", style = MaterialTheme.typography.labelSmall)
                    }
                }
            )
        },
        bottomBar = {
            NavigationBar {
                NavigationBarItem(selected = selectedScreen == "home", onClick = { selectedScreen = "home" },
                    icon = { Text("⌂") }, label = { Text("الرئيسية") })
                NavigationBarItem(selected = selectedScreen == "customers", onClick = { selectedScreen = "customers" },
                    icon = { Text("👥") }, label = { Text("العملاء") })
            }
        }
    ) { padding ->
        when (selectedScreen) {
            "customers" -> CustomersScreen(repository, Modifier.padding(padding))
            else -> HomeScreen(repository, Modifier.padding(padding), onCustomers = { selectedScreen = "customers" })
        }
    }
}

@Composable
private fun HomeScreen(repository: CustomerRepository, modifier: Modifier = Modifier, onCustomers: () -> Unit) {
    val count by repository.observeCount().collectAsState(initial = 0)
    LazyColumn(modifier.fillMaxSize().padding(16.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
        item {
            Text("أهلاً بيك", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
            Text("إدارة شغلك ومتابعة عمليات الصيانة من مكان واحد")
        }
        item {
            Card(Modifier.fillMaxWidth()) {
                Column(Modifier.padding(18.dp)) {
                    Text("إجمالي العملاء", style = MaterialTheme.typography.titleMedium)
                    Text(count.toString(), style = MaterialTheme.typography.displaySmall, fontWeight = FontWeight.Bold)
                }
            }
        }
        item {
            Button(onClick = onCustomers, modifier = Modifier.fillMaxWidth()) { Text("إدارة العملاء") }
        }
        item {
            Text("باقي أقسام النظام هتتضاف على مراحل بعد اختبار قاعدة البيانات ودورة العملاء.",
                style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun CustomersScreen(repository: CustomerRepository, modifier: Modifier = Modifier) {
    var search by remember { mutableStateOf("") }
    var showAdd by remember { mutableStateOf(false) }
    var editing by remember { mutableStateOf<Customer?>(null) }
    var message by remember { mutableStateOf<String?>(null) }
    val customers by repository.observeCustomers(search).collectAsState(initial = emptyList())
    val scope = rememberCoroutineScope()

    Column(modifier.fillMaxSize().padding(16.dp)) {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text("العملاء", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
            Button(onClick = { editing = null; showAdd = true }) { Text("إضافة عميل") }
        }
        Spacer(Modifier.height(12.dp))
        OutlinedTextField(value = search, onValueChange = { search = it }, modifier = Modifier.fillMaxWidth(),
            label = { Text("بحث بالاسم أو رقم الهاتف") }, singleLine = true)
        Spacer(Modifier.height(8.dp))
        if (customers.isEmpty()) {
            Text(if (search.isBlank()) "لسه مفيش عملاء. ابدأ بإضافة أول عميل." else "مفيش نتائج للبحث ده.",
                modifier = Modifier.padding(vertical = 24.dp))
        } else {
            LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                items(customers, key = { it.id }) { customer ->
                    Card(Modifier.fillMaxWidth().clickable { editing = customer; showAdd = true }) {
                        Row(Modifier.fillMaxWidth().padding(14.dp), horizontalArrangement = Arrangement.SpaceBetween) {
                            Column(Modifier.weight(1f)) {
                                Text(customer.name, fontWeight = FontWeight.Bold)
                                Text(customer.phone, style = MaterialTheme.typography.bodyMedium)
                                if (customer.address.isNotBlank()) Text(customer.address, style = MaterialTheme.typography.bodySmall)
                            }
                            TextButton(onClick = {
                                scope.launch { repository.archive(customer.id) }
                            }) { Text("أرشفة") }
                        }
                    }
                }
            }
        }
    }

    if (showAdd) {
        CustomerDialog(
            initial = editing,
            onDismiss = { showAdd = false },
            onSave = { customer ->
                scope.launch {
                    try {
                        repository.save(customer)
                        message = "تم حفظ بيانات العميل"
                        showAdd = false
                    } catch (e: Exception) {
                        message = e.message ?: "تعذر حفظ العميل"
                    }
                }
            }
        )
    }
    message?.let { text ->
        AlertDialog(onDismissRequest = { message = null }, confirmButton = {
            TextButton(onClick = { message = null }) { Text("حسناً") }
        }, text = { Text(text) })
    }
}

@Composable
private fun CustomerDialog(initial: Customer?, onDismiss: () -> Unit, onSave: (Customer) -> Unit) {
    var name by remember(initial?.id) { mutableStateOf(initial?.name.orEmpty()) }
    var phone by remember(initial?.id) { mutableStateOf(initial?.phone.orEmpty()) }
    var address by remember(initial?.id) { mutableStateOf(initial?.address.orEmpty()) }
    var notes by remember(initial?.id) { mutableStateOf(initial?.notes.orEmpty()) }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (initial == null) "إضافة عميل جديد" else "تعديل بيانات العميل") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(name, { name = it }, label = { Text("اسم العميل *") }, singleLine = true)
                OutlinedTextField(phone, { phone = it }, label = { Text("رقم الهاتف *") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone), singleLine = true)
                OutlinedTextField(address, { address = it }, label = { Text("العنوان") })
                OutlinedTextField(notes, { notes = it }, label = { Text("ملاحظات") })
            }
        },
        confirmButton = {
            TextButton(enabled = name.isNotBlank() && phone.isNotBlank(), onClick = {
                onSave(Customer(id = initial?.id ?: java.util.UUID.randomUUID().toString(),
                    name = name, phone = phone, address = address, notes = notes,
                    createdAt = initial?.createdAt ?: System.currentTimeMillis()))
            }) { Text("حفظ") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("إلغاء") } }
    )
}
