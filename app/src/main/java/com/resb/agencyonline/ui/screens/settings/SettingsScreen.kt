package com.resb.agencyonline.ui.screens.settings

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
//noinspection UsingMaterialAndMaterial3Libraries
import androidx.compose.material.IconButton
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.navigation.NavController
import com.resb.agencyonline.network.SessionManager
import com.resb.agencyonline.ui.theme.*
import com.resb.agencyonline.ui.components.MobileOptimizedCard
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsScreen(
    onBackPressed: () -> Unit,
    drawerState: DrawerState,
    navController: NavController,
    sessionManager: SessionManager
) {
    var selectedModule by remember { mutableStateOf<SettingsModule?>(null) }
    var lastSelectedModuleId by rememberSaveable { mutableStateOf<String?>(null) }
    val scope = rememberCoroutineScope()

    BackHandler {
        navController.navigate("dashboard") {
            popUpTo("dashboard") { inclusive = true }
        }
    }
    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        if (selectedModule != null) selectedModule!!.title
                        else "Settings",
                        color = SurfaceLight
                    )
                },
                navigationIcon = {
                    IconButton(onClick = {
                        scope.launch { drawerState.open() }
                    }) {
                        Icon(
                            Icons.Default.Menu, contentDescription = "Menu",
                            tint = SurfaceLight
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = PrimaryGreen
                ),
                windowInsets = WindowInsets(0.dp)
            )
        }
    ) { paddingValues ->

        if (selectedModule == null) {
            SettingsMainScreen(
                modifier = Modifier.padding(paddingValues),
                onModuleSelected = { module ->
                    lastSelectedModuleId = module.id
                    selectedModule = module
                },
                sessionManager = sessionManager,
                lastSelectedModuleId = lastSelectedModuleId
            )
        } else {
            SettingsModuleScreen(
                module = selectedModule!!,
                modifier = Modifier.padding(paddingValues),
                navController = navController,
                sessionManager = sessionManager
            )
        }

    }
}

@Composable
fun SettingsMainScreen(
    modifier: Modifier = Modifier,
    onModuleSelected: (SettingsModule) -> Unit,
    sessionManager: SessionManager,
    lastSelectedModuleId: String? = null
) {
    val role = sessionManager.getUser()?.role ?: ""
    val settingsModules = remember {
        if (role == "RESBADMIN" || role == "ADMIN")
            listOf(
                SettingsModule.RestaurantProfile,
                SettingsModule.Customer,
                SettingsModule.CustomerGroup,
                SettingsModule.EmpId,
                SettingsModule.Staff,
                SettingsModule.Role,
                SettingsModule.Unit,
                SettingsModule.Tax,
                SettingsModule.GeneralSettings,
                SettingsModule.Counter,
                SettingsModule.VoucherType,
                SettingsModule.CreateVoucher,
                SettingsModule.Printer,
                SettingsModule.PrinterSetting,
                SettingsModule.Print,
                SettingsModule.FormLayout,
                SettingsModule.Configuration,
                SettingsModule.FormSettingsManager,
                SettingsModule.ResetData,
                SettingsModule.ChangeCompany,
                SettingsModule.ChangePassword,
                SettingsModule.Support
            )
        else
            listOf(
                SettingsModule.RestaurantProfile,
                SettingsModule.Customer,
                SettingsModule.CustomerGroup,
                SettingsModule.EmpId,
                SettingsModule.Staff,
                SettingsModule.Role,
                SettingsModule.Unit,
                SettingsModule.Tax,
                SettingsModule.GeneralSettings,
                SettingsModule.Counter,
                SettingsModule.VoucherType,
                SettingsModule.CreateVoucher,
                SettingsModule.Printer,
                SettingsModule.PrinterSetting,
                SettingsModule.Print,
                SettingsModule.FormLayout,
                SettingsModule.Configuration,
                SettingsModule.FormSettingsManager,
                SettingsModule.ChangeCompany,
                SettingsModule.ChangePassword,
                SettingsModule.Support
            )
    }

    val listState = rememberLazyListState()

    // Scroll to the previously selected item when returning from a sub-screen
    LaunchedEffect(lastSelectedModuleId) {
        if (lastSelectedModuleId != null) {
            val index = settingsModules.indexOfFirst { it.id == lastSelectedModuleId }
            if (index >= 0) {
                // +1 to account for the header item at position 0
                listState.animateScrollToItem(index = index + 1)
            }
        }
    }

    LazyColumn(
        state = listState,
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Text(
                text = "System Configuration",
                style = MaterialTheme.typography.headlineMedium,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.padding(bottom = 8.dp)
            )
        }

        items(settingsModules) { module ->
            SettingsModuleCard(
                module = module,
                isSelected = module.id == lastSelectedModuleId,
                onClick = { onModuleSelected(module) }
            )
        }
    }
}

@Composable
fun SettingsModuleCard(
    module: SettingsModule,
    onClick: () -> Unit,
    isSelected: Boolean = false
) {
    val borderModifier = if (isSelected)
        Modifier.border(
            width = 2.dp,
            color = PrimaryGreen,
            shape = RoundedCornerShape(20.dp)
        )
    else Modifier

    MobileOptimizedCard(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp)
            .then(borderModifier),
        onClick = onClick
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = module.icon,
                contentDescription = module.title,
                tint = PrimaryGreen,
                modifier = Modifier.size(32.dp)
            )

            Spacer(modifier = Modifier.width(16.dp))

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = module.title,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                    color = if (isSelected) PrimaryGreen else MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = module.description,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            Icon(
                imageVector = Icons.Default.ChevronRight,
                contentDescription = "Open",
                tint = if (isSelected) PrimaryGreen else MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
fun SettingsModuleScreen(
    module: SettingsModule,
    modifier: Modifier = Modifier,
    navController: NavController,
    sessionManager: SessionManager
) {
    when (module) {
        is SettingsModule.Area -> {
            navController.navigate("area_setting")
        }

        is SettingsModule.Table -> {
            navController.navigate("table_setting")
        }

        is SettingsModule.MenuItem -> {
            navController.navigate("menu_item_settings")
        }

        is SettingsModule.Menu -> {
            navController.navigate("menu_settings")
        }

        is SettingsModule.MenuCategory -> {
            navController.navigate("menu_category_settings")
        }

        is SettingsModule.Customer -> {
            navController.navigate("customer_setting")
        }

        is SettingsModule.CustomerGroup -> {
            navController.navigate("customer_group_setting")
        }

        is SettingsModule.EmpId -> {
            navController.navigate("emp_id_setting")
        }

        is SettingsModule.Staff -> {
            navController.navigate("staff_setting")
        }

        is SettingsModule.Role -> {
            navController.navigate("role_setting")
        }

        is SettingsModule.Printer -> {
            navController.navigate("printer_setting")
        }

        is SettingsModule.Print -> {
            navController.navigate("print_settings")
        }

        is SettingsModule.FormLayout -> {
            navController.navigate("form_settings")
        }

        is SettingsModule.Configuration -> {
            navController.navigate("configuration_setting")
        }

        is SettingsModule.FormSettingsManager -> {
            navController.navigate("form_settings_manager")
        }

        is SettingsModule.Tax -> {
            navController.navigate("tax_setting")
        }

        is SettingsModule.RestaurantProfile -> {
            navController.navigate("restaurant_profile_setting")
        }

        is SettingsModule.GeneralSettings -> {
            navController.navigate("general_settings")
        }

        is SettingsModule.CreateVoucher -> {
            navController.navigate("voucher_setting")
        }

        is SettingsModule.Counter -> {
            navController.navigate("counter_setting")
        }

        is SettingsModule.Language -> {
            navController.navigate("language_setting")
        }

        is SettingsModule.PrinterSetting -> {
            navController.navigate("template_screen")
        }

        is SettingsModule.Unit -> {
            navController.navigate("unit_setting")
        }

        is SettingsModule.KitchenCategory -> {
            navController.navigate("kitchen_category_setting")
        }

        is SettingsModule.VoucherType -> {
            navController.navigate("voucher_type_setting")
        }

        is SettingsModule.ChangePassword -> {
            navController.navigate("change_password")
        }

        is SettingsModule.ChangeCompany -> {
            navController.navigate("change_company")
        }

        is SettingsModule.Support -> {
            navController.navigate("support")
        }

        is SettingsModule.ResetData -> {
            navController.navigate("reset_data")
        }
    }
}

sealed class SettingsModule(
    val id: String,
    val title: String,
    val description: String,
    val icon: ImageVector,
    val fields: List<String>
) {
    object Area : SettingsModule(
        "area",
        "Area",
        "Manage dining areas and zones",
        Icons.Default.LocationOn,
        listOf("name", "status")
    )

    object ChangeCompany : SettingsModule(
        "change_company",
        "Change Company",
        "Change Company",
        Icons.Default.Business,
        listOf("company_id")
    )

    object ChangePassword : SettingsModule(
        "change_password",
        "Change Password",
        "Manage Password",
        Icons.Default.ChangeCircle,
        listOf("oldPassword", "newPassword", "ConfirmPassword")
    )

    object Table : SettingsModule(
        "table",
        "Table",
        "Manage tables and seating arrangements",
        Icons.Default.TableRestaurant,
        listOf("table_number", "area_id", "capacity", "status")
    )

    object Menu : SettingsModule(
        "menu",
        "Menu",
        "Manage restaurant menus",
        Icons.Default.MenuBook,
        listOf("name", "description", "is_active")
    )

    object MenuCategory : SettingsModule(
        "menu_category",
        "Menu Category",
        "Manage menu categories",
        Icons.Default.Category,
        listOf("name", "description", "sort_order")
    )

    object MenuItem : SettingsModule(
        "menu_item",
        "Menu Item",
        "Manage menu items and dishes",
        Icons.Default.Restaurant,
        listOf("name", "name_tamil", "category_id", "rate", "ac_rate", "parcel_rate", "description")
    )

    object Customer : SettingsModule(
        "customer",
        "Customer",
        "Manage customer information",
        Icons.Default.Person,
        listOf("name", "phone", "email", "address")
    )

    object CustomerGroup : SettingsModule(
        "customer_group",
        "Customer Group",
        "Manage customer groups",
        Icons.Default.Group,
        listOf("group_name", "fullname", "tamiltext", "order")
    )

    object EmpId : SettingsModule(
        "emp_id",
        "Employee IDs",
        "Manage employee IDs for transaction details",
        Icons.Default.Badge,
        listOf("emp_id", "emp_name", "fullname", "order", "posting")
    )

    object Print : SettingsModule(
        "print",
        "Print",
        "Manage Print Customization",
        Icons.Default.Print,
        listOf("name", "phone", "email", "address")
    )

    object FormLayout : SettingsModule(
        "form_layout",
        "Form Layout",
        "Customize form column captions and alignment",
        Icons.Default.ViewColumn,
        listOf("form_name", "heading", "width", "alignment")
    )

    object Configuration : SettingsModule(
        "configuration",
        "Configuration Settings",
        "Manage form configuration captions and options",
        Icons.Default.Tune,
        listOf("formname", "caption", "order", "ans")
    )

    object FormSettingsManager : SettingsModule(
        "form_settings_manager",
        "Form Settings Data",
        "Manage form settings fields, key-value data and forms",
        Icons.Default.DynamicForm,
        listOf("formname", "field", "data")
    )

    object Staff : SettingsModule(
        "staff",
        "Staff",
        "Manage staff members",
        Icons.Default.People,
        listOf("name", "phone", "email", "role_id", "hire_date")
    )

    object Role : SettingsModule(
        "role",
        "Role",
        "Manage user roles and permissions",
        Icons.Default.Security,
        listOf("name", "description", "permissions")
    )

    object Printer : SettingsModule(
        "printer",
        "Printer",
        "Manage printers and print settings",
        Icons.Default.Print,
        listOf("name", "ip_address", "port", "type", "location")
    )

    object Tax : SettingsModule(
        "tax",
        "Tax",
        "Manage tax rates and configurations",
        Icons.Default.Calculate,
        listOf("name", "rate", "type", "is_active")
    )

    object RestaurantProfile : SettingsModule(
        "restaurant_profile",
        "Company Profile",
        "Manage company profile",
        Icons.Default.Store,
        listOf("name", "address", "phone", "email")
    )

    object GeneralSettings : SettingsModule(
        "general_settings",
        "General Settings",
        "Manage general settings",
        Icons.Default.Settings,
        listOf("currency", "language", "timezone")
    )

    object CreateVoucher : SettingsModule(
        "create_voucher",
        "Create Voucher",
        "Create vouchers",
        Icons.Default.LocalOffer,
        listOf("code", "discount", "expiry_date")
    )

    object Counter : SettingsModule(
        "counter",
        "Counter",
        "Manage counter",
        Icons.Default.PointOfSale,
        listOf("name")
    )

    object Language : SettingsModule(
        "language",
        "Language",
        "Manage application languages",
        Icons.Default.Language,
        listOf("name", "code")
    )

    object PrinterSetting : SettingsModule(
        "printer_setting",
        "Receipt Template",
        "Manage receipt templates",
        Icons.Default.Kitchen,
        listOf("name", "ip_address", "port", "type", "location")
    )


    object Unit : SettingsModule(
        "unit",
        "Unit",
        "Manage measurement units",
        Icons.Default.Scale,
        listOf("name", "is_active")
    )


    object KitchenCategory : SettingsModule(
        "kitchen_category",
        "Kitchen Category",
        "Manage kitchen categories",
        Icons.Default.Kitchen,
        listOf("name", "is_active")
    )

    object VoucherType : SettingsModule(
        "voucher_type",
        "Voucher Type",
        "Manage voucher types",
        Icons.Default.Category,
        listOf("name", "is_active")
    )

    object Support : SettingsModule(
        "support",
        "Help & Support",
        "Get help and tutorials for using the app",
        Icons.Default.Help,
        listOf("tutorials", "documentation")
    )

    object ResetData : SettingsModule(
        "reset_data",
        "Reset Data",
        "Reset application data",
        Icons.Default.Delete,
        listOf("confirm")
    )
}

data class SettingsItem(
    val id: String,
    val name: String,
    val description: String,
    val data: Map<String, String>
)

sealed class SettingsUiState {
    object Loading : SettingsUiState()
    data class Success(val items: List<SettingsItem>) : SettingsUiState()
    data class Error(val message: String) : SettingsUiState()
}
