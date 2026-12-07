package com.resb.agencyonline.network

import com.resb.agencyonline.model.*
import com.resb.agencyonline.util.persistConfiguredTransactionDetails
import okhttp3.MultipartBody
import okhttp3.ResponseBody
import retrofit2.Response
import retrofit2.http.*

/**
 * API service interface for network operations
 * Includes endpoints with offline caching policies
 */

interface ApiService {

    /**
     * Authentication
     */

    @GET("companyMaster/checkCompanyCode/{companyCode}")
    suspend fun checkIsBlock(
        @Path("companyCode") companyCode: String
    ): ApiResponse<Boolean>

    @GET("companyMaster/checkExistsOrNotByMailId/{mailId}")
    suspend fun checkIsBlockByMailId(
        @Path("mailId") mailId: String,
        @Header("X-Tenant-ID") tenantId: String
    ): ApiResponse<TblCompanyMaster?>

    @POST("auth/staff")
    suspend fun login(
        @Header("X-Tenant-ID") tenantId: String,
        @Body request: LoginRequest
    ): ApiResponse<AuthResponse>

    @PUT("auth/changePassword/{staff_id}")
    suspend fun changePassword(
        @Path("staff_id") staffId: String,
        @Body passwordRequest: ChangePasswordRequest,
        @Header("X-Tenant-ID") tenantId: String
    ): ApiResponse<Boolean>

    @Multipart
    @POST("logo/upload/{companyCode}")
    suspend fun uploadLogo(
        @Path("companyCode") companyCode: String,
        @Part file: MultipartBody.Part,
        @Header("X-Tenant-ID") tenantId: String
    ): Response<Unit>

    /**
     * Branch Management
     */

    @POST("branches/create")
    suspend fun createBranch(
        @Body branch: TblBranchRequest,
        @Header("X-Tenant-ID") tenantId: String
    ): Response<TblBranchResponse>

    @GET("branches/getBranchCode")
    suspend fun getBranchCode(
        @Header("X-Tenant-ID") tenantId: String
    ): Response<Map<String, String>>

    @GET("branches/getByCompanyMasterCode/{companyMasterCode}")
    suspend fun getBranches(
        @Path("companyMasterCode") companyMasterCode: String,
        @Header("X-Tenant-ID") tenantId: String
    ): Response<List<TblBranchResponse>>

    /**
     * Auditing Management
     */

    @POST("auditing/createAuditing")
    suspend fun createAuditing(
        @Body auditingRequest: TblAuditingRequest,
        @Header("X-Tenant-ID") tenantId: String
    ): Response<TblAuditingResponse>

    @GET("auditing/getAuditingAll")
    suspend fun getAuditing(
        @Header("X-Tenant-ID") tenantId: String
    ): Response<List<TblAuditingResponse>>



    /**
     * Day Close
     */

    @POST("dayClose/create")
    suspend fun addDayClose(
        @Query("staff_id") staffId: Long,
        @Header("X-Tenant-ID") tenantId: String
    ): Response <ApiResponse<DayCloseResponse>>

    /**
     * Dashboard Management
     */

    @GET("invDashboard/metrics")
    suspend fun getDashboardMetrics(@Header("X-Tenant-ID") tenantId: String): Response<InvDashboardMetrics>

    @GET("invDashboard/getPayModeAmountApp")
    suspend fun getPayModeAmount(@Header("X-Tenant-ID") tenantId: String): Response<List<PaymentModeDataResponse>>

    @GET("invDashboard/getWeeklySales")
    suspend fun getWeeklySales(@Header("X-Tenant-ID") tenantId: String): Response<List<WeeklySalesData>>

    /**
     * Menu Management
     */

    @GET("menu/checkExistsOrNot")
    suspend fun checkMenuExists(
        @Query("menu_name") menuName: String,
        @Header("X-Tenant-ID") tenantId: String
    ): Response<ApiResponse<Boolean>>

    @GET("menu/getMenusByIsActive")
    suspend fun getAllMenus(@Header("X-Tenant-ID") tenantId: String): Response<List<Menu>>

    @POST("menu/addMenu")
    suspend fun createMenu(
        @Body menu: Menu,
        @Header("X-Tenant-ID") tenantId: String
    ): Response<Menu>

    @PUT("menu/updateMenus/{menu_id}")
    suspend fun updateMenu(
        @Path("menu_id") id: String,
        @Body menu: Menu,
        @Header("X-Tenant-ID") tenantId: String
    ): Response<Int>

    @DELETE("menu/deleteMenuById/{menu_id}")
    suspend fun deleteMenu(
        @Path("menu_id") id: String,
        @Header("X-Tenant-ID") tenantId: String
    ): Response<ResponseBody>

    @GET("menu/getMaxOrderBy")
    suspend fun getOrderBy(@Header("X-Tenant-ID") tenantId: String): Response<Map<String, Long>>

    /**
     * MenuCategory Management
     */

    @GET("menu/itemCategory/getItemCategoryByIsActive")
    suspend fun getAllMenuCategories(@Header("X-Tenant-ID") tenantId: String): Response<List<MenuCategoryResponse>>

    @POST("menu/itemCategory/addItemCategory")
    suspend fun createMenuCategory(
        @Body category: MenuCategoryRequest,
        @Header("X-Tenant-ID") tenantId: String
    ): Response<MenuCategoryResponse>

    @PUT("menu/itemCategory/updateItemCategory/{item_cat_id}")
    suspend fun updateMenuCategory(
        @Path("item_cat_id") id: String,
        @Body category: MenuCategoryRequest,
        @Header("X-Tenant-ID") tenantId: String
    ): Response<Int>

    @DELETE("menu/itemCategory/deleteItemCategoryById/{item_cat_id}")
    suspend fun deleteMenuCategory(
        @Path("item_cat_id") id: String,
        @Header("X-Tenant-ID") tenantId: String
    ): Response<ResponseBody>

    @GET("menu/itemCategory/getMaxOrderBy")
    suspend fun getMenuCategoryOrderBy(@Header("X-Tenant-ID") tenantId: String): Response<Map<String, Long>>

    // Check whether Item Category exists (by groupId and name)
    @GET("menu/itemCategory/checkExistsOrNot")
    suspend fun checkExistsOrNotItemCategory(
        @Query("item_cat_group_id") itemCatGroupId: String,
        @Query("item_cat_name") itemCatName: String,
        @Header("X-Tenant-ID") tenantId: String
    ): Response<ApiResponse<Boolean>>

    /**
     * MenuItem Management
     */

    @GET("menu/menuItem/checkExistsOrNot")
    suspend fun checkMenuItemExists(
        @Query("menu_item_name") menuItemName: String,
        @Header("X-Tenant-ID") tenantId: String
    ): Response<ApiResponse<Boolean>>

    @POST("menu/menuItem/addMenuItem")
    suspend fun createMenuItem(
        @Body menuItem: TblMenuItemRequest,
        @Header("X-Tenant-ID") tenantId: String
    ): Response<TblMenuItemResponse>

    @PUT("menu/menuItem/updateMenuItems/{menu_item_id}")
    suspend fun updateMenuItem(
        @Path("menu_item_id") id: String,
        @Body menuItem: TblMenuItemRequest,
        @Header("X-Tenant-ID") tenantId: String
    ): Response<Int>

    @DELETE("menu/menuItem/deleteMenuItemById/{menu_item_id}")
    suspend fun deleteMenuItem(
        @Path("menu_item_id") id: String,
        @Header("X-Tenant-ID") tenantId: String
    ): Response<ResponseBody>

    @DELETE("menu/menuItem/delete/{menu_item_id}")
    suspend fun deleteMenuItemForBatch(
        @Path("menu_item_id") id: String,
        @Header("X-Tenant-ID") tenantId: String
    ): Response<Int>

    @GET("menu/menuItem/getMenuItemsByIsActive")
    suspend fun getMenuItems(@Header("X-Tenant-ID") tenantId: String): Response<List<TblMenuItemResponse>>

    @GET("menu/menuItem/getMenuItemsByIsActive")
    suspend fun getAllMenuItems(@Header("X-Tenant-ID") tenantId: String): Response<List<TblMenuItemResponse>>

    @GET("menu/menuItem/search")
    suspend fun searchMenuItems(
        @Query("query") query: String,
        @Header("X-Tenant-ID") tenantId: String
    ): Response<List<TblMenuItemResponse>>

    @GET("menu/menuItem/getMaxOrderBy")
    suspend fun getMenuItemOrderBy(@Header("X-Tenant-ID") tenantId: String): Response<Map<String, Long>>

    @GET("menu/menuItem/getItemByIsInventory")
    suspend fun getMenuItemByIsInventory(@Header("X-Tenant-ID") tenantId: String): Response<List<TblMenuItemResponse>>

    @GET("menu/menuItem/getMenuItem/{menu_item_id}")
    suspend fun getMenuItemById(
        @Path("menu_item_id") id: String,
        @Header("X-Tenant-ID") tenantId: String
    ): Response<TblMenuItemResponse>

    @Multipart
    @POST("menu/menuItem/import")
    suspend fun importMenuItems(
        @Part file: MultipartBody.Part,
        @Header("X-Tenant-ID") tenantId: String
    ): Response<String>

    /**
     * ItemCategoryGroup Management
     */

    @POST("menu/itemCategoryGroup/addItemCategoryGroup")
    suspend fun createItemCategoryGroup(
        @Body itemCategoryGroup: TblInvItemCategoryGroup,
        @Header("X-Tenant-ID") tenantId: String
    ): Response<TblInvItemCategoryGroup>


    // Get active Item Category Groups
    @GET("menu/itemCategoryGroup/getItemCategoryByIsActive")
    suspend fun getItemCategoryByIsActive(
        @Header("X-Tenant-ID") tenantId: String
    ): Response<List<TblInvItemCategoryGroup>>


    // Get all Item Category Groups
    @GET("menu/itemCategoryGroup/getItemCategories")
    suspend fun getItemCategories(
        @Header("X-Tenant-ID") tenantId: String
    ): Response<List<TblInvItemCategoryGroup>>


    // Get single Item Category Group
    @GET("menu/itemCategoryGroup/getItemCategory/{item_cat_id}")
    suspend fun getItemCategory(
        @Path("item_cat_id") itemCatId: String,
        @Header("X-Tenant-ID") tenantId: String
    ): Response<TblInvItemCategoryGroup>


    // Update Item Category Group
    @PUT("menu/itemCategoryGroup/updateItemCategory/{item_cat_id}")
    suspend fun updateItemCategory(
        @Path("item_cat_id") itemCatId: String,
        @Body itemCategory: TblInvItemCategoryGroup,
        @Header("X-Tenant-ID") tenantId: String
    ): Response<Int>


    // Delete Item Category Group
    @DELETE("menu/itemCategoryGroup/deleteItemCategoryById/{item_cat_group_id}")
    suspend fun deleteItemCategory(
        @Path("item_cat_group_id") itemCatGroupId: String,
        @Header("X-Tenant-ID") tenantId: String
    ): Response<ResponseBody>


    // Check whether Item Category Group exists
    @GET("menu/itemCategoryGroup/checkExistsOrNot")
    suspend fun checkExistsOrNotItemCategoryGroup(
        @Query("item_cat_name") itemCatName: String,
        @Header("X-Tenant-ID") tenantId: String
    ): Response<ApiResponse<Boolean>>


    // Get maximum order by
    @GET("menu/itemCategoryGroup/getMaxOrderBy")
    suspend fun getMaxOrderByItemCategoryGroup(
        @Header("X-Tenant-ID") tenantId: String
    ): Response<Map<String, Long>>

    /**
     * Order Management
     */

    @POST("order/addOrderByCounterId")
    suspend fun createOrder(
        @Body orderRequest: OrderMaster,
        @Header("X-Tenant-ID") tenantId: String,
        @Query("counterId") counterId: Long,
        @Query("type") type: String
    ): Response<TblOrderResponse>

    @GET("order/getOrder/{order_master_id}")
    suspend fun getOrderMasterById(
        @Path("order_master_id") orderId: String,
        @Header("X-Tenant-ID") tenantId: String
    ): Response<TblOrderResponse>

    @POST("order/orderDetails/addAllOrderDetails")
    suspend fun createOrderDetails(
        @Body orderRequest: List<OrderDetails>,
        @Header("X-Tenant-ID") tenantId: String
    ): Response<List<TblOrderDetailsResponse>>

    @GET("order/getOrderByTableId/{table_id}")
    suspend fun getOpenOrderMasterForTable(
        @Path("table_id") tableId: Long,
        @Header("X-Tenant-ID") tenantId: String
    ): Response<TblOrderResponse>

    @GET("order/getOrderNoByCounterId")
    suspend fun getOrderNo(
        @Header("X-Tenant-ID") tenantId: String,
        @Query("counterId") counterId: String,
        @Query("type") type: String
    ): Map<String, String>

    @GET("order/orderDetails/getKotNO")
    suspend fun getKotNo(@Header("X-Tenant-ID") tenantId: String): Map<String, Int>

    @GET("order/getOrdersByRunning")
    suspend fun getAllOrders(@Header("X-Tenant-ID") tenantId: String): Response<List<TblOrderResponse>>

    @GET("order/getRunningOrderAmount/{order_master_id}")
    suspend fun getRunningOrderAmount(
        @Path("order_master_id") orderId: String,
        @Header("X-Tenant-ID") tenantId: String
    ): Response<Map<String, Double>>

    @GET("order/getOrderNoForEdit/{table_id}")
    suspend fun getOpenOrderItemsForTable(
        @Path("table_id") tableId: Long,
        @Header("X-Tenant-ID") tenantId: String
    ): Response<Map<String, Int>>

    @GET("order/orderDetails/getOrdersDetailsByOrderIdApp/{order_master_id}")
    suspend fun getOpenOrderDetailsForTable(
        @Path("order_master_id") orderId: String,
        @Header("X-Tenant-ID") tenantId: String
    ): Response<List<TblOrderDetailsResponse>>

    @GET("order/orderDetails/getOrdersDetailsByIsActive")
    suspend fun getAllOrderDetails(@Header("X-Tenant-ID") tenantId: String): Response<List<TblOrderDetailsResponse>>

    @POST("print/bill")
    suspend fun printReceipt(
        @Body bill: Bill,
        @Header("X-Tenant-ID") tenantId: String
    ): Response<ResponseBody>

    @GET("print/eod/{paperWidth}")
    suspend fun printEOD(
        @Path("paperWidth") paperWidth: Int,
        @Query("fromDate") fromDate: String,
        @Query("toDate") toDate: String,
        @Header("X-Tenant-ID") tenantId: String
    ): Response<ResponseBody>

    @POST("print/bill/preview")
    suspend fun getBillPreview(
        @Body bill: Bill,
        @Header("X-Tenant-ID") tenantId: String
    ): Response<ResponseBody>

    @POST("print/menuItems/{paperWidth}")
    suspend fun printMenuItems(
        @Path("paperWidth") paperWidth:Int,
        @Body menuItems:List<TblMenuItemResponse>,
        @Header("X-Tenant-ID") tenantId: String
    ): Response<ResponseBody>

    @GET("order/updateOrderStatusByOrderId/{order_master_id}")
    suspend fun updateOrderStatus(
        @Path("order_master_id") orderId: String,
        @Query("orderStatus") statusUpdate: String,
        @Header("X-Tenant-ID") tenantId: String
    ): Response<Int>

    @POST("table/table/changeTable")
    suspend fun changeTable(
        @Body tableRequest: ChangeTable,
        @Header("X-Tenant-ID") tenantId: String
    ): Response<Int>

    @POST("order/mergeTable")
    suspend fun mergeTables(
        @Body mergeRequest: MergeTable,
        @Header("X-Tenant-ID") tenantId: String
    ): Response<Int>

    @DELETE("order/orderDetails/deleteOrderDetailsById/{order_details_id}")
    suspend fun deleteOrderDetails(
        @Path("order_details_id") orderDetailsId: Long,
        @Header("X-Tenant-ID") tenantId: String
    ): Response<Int>

    @POST("order/orderDetails/updateAllOrderDetails")
    suspend fun updateOrderDetails(
        @Body orderRequest: List<OrderDetails>,
        @Header("X-Tenant-ID") tenantId: String
    ): Response<List<TblOrderDetailsResponse>>


    /**
     * Settings Management
     */

    /**
     * CounterSettings Management
     */

    @GET("settings/counter/checkExistsOrNot")
    suspend fun checkCounterExists(
        @Query("counter_name") counterName: String,
        @Header("X-Tenant-ID") tenantId: String
    ): Response<ApiResponse<Boolean>>

    @GET("settings/counter/getCounterByIsActive")
    suspend fun getCounters(@Header("X-Tenant-ID") tenantId: String): List<TblCounter>

    @GET("settings/counter/getCounter/{counter_id}")
    suspend fun getCounterById(
        @Path("counter_id") id: Long,
        @Header("X-Tenant-ID") tenantId: String
    ): TblCounter

    @POST("settings/counter/addCounter")
    suspend fun createCounter(
        @Body counter: TblCounter,
        @Header("X-Tenant-ID") tenantId: String
    ): TblCounter

    @PUT("settings/counter/updateCounter/{counter_id}")
    suspend fun updateCounter(
        @Path("counter_id") id: Long,
        @Body counter: TblCounter,
        @Header("X-Tenant-ID") tenantId: String
    ): Int

    @DELETE("settings/counter/deleteCounterById/{counter_id}")
    suspend fun deleteCounter(
        @Path("counter_id") id: Long,
        @Header("X-Tenant-ID") tenantId: String
    ): Response<String>

    /**
     * RoleSettings Management
     */

    @GET("role/checkExistsOrNot/{role}")
    suspend fun checkRoleExists(
        @Path("role") role: String,
        @Header("X-Tenant-ID") tenantId: String
    ): Response<ApiResponse<Boolean>>

    @GET("role/getRoleByIsActive")
    suspend fun getRoles(@Header("X-Tenant-ID") tenantId: String): Response<List<Role>>

    @GET("role/{role_id}")
    suspend fun getRoleById(
        @Path("role_id") id: String,
        @Header("X-Tenant-ID") tenantId: String
    ): Response<Role>

    @POST("role/addRole")
    suspend fun createRole(
        @Body role: Role,
        @Header("X-Tenant-ID") tenantId: String
    ): Response<Role>

    @PUT("role/updateRole/{role_id}")
    suspend fun updateRole(
        @Path("role_id") id: String,
        @Body role: Role,
        @Header("X-Tenant-ID") tenantId: String
    ): Response<Int>

    @DELETE("role/deleteRoleById/{role_id}")
    suspend fun deleteRole(
        @Path("role_id") id: String,
        @Header("X-Tenant-ID") tenantId: String
    )

    /**
     * TaxSettings Management
     */

    @GET("settings/tax/checkExistsOrNot")
    suspend fun checkTaxExists(
        @Query("tax_name") taxName: String,
        @Header("X-Tenant-ID") tenantId: String
    ): Response<ApiResponse<Boolean>>

    @GET("settings/tax/getTaxByIsActive")
    suspend fun getTaxes(@Header("X-Tenant-ID") tenantId: String): List<Tax>

    @GET("settings/tax/getTax/{tax_id}")
    suspend fun getTaxById(
        @Path("tax_id") id: String,
        @Header("X-Tenant-ID") tenantId: String
    ): Tax

    @POST("settings/tax/addTax")
    suspend fun createTax(
        @Body tax: Tax,
        @Header("X-Tenant-ID") tenantId: String
    ): Tax

    @PUT("settings/tax/updateTax/{id}")
    suspend fun updateTax(
        @Path("id") id: String,
        @Body tax: Tax,
        @Header("X-Tenant-ID") tenantId: String
    ): Int

    @DELETE("settings/tax/deleteTaxById/{id}")
    suspend fun deleteTax(
        @Path("id") id: String,
        @Header("X-Tenant-ID") tenantId: String
    )

    /**
     * RestaurantProfileSettings Management
     */

    @GET("company/getCompany/{company_code}")
    suspend fun getRestaurantProfile(
        @Path("company_code") companyCode: String,
        @Header("X-Tenant-ID") tenantId: String
    ): RestaurantProfile

    @PUT("company/updateCompany/{company_code}")
    suspend fun updateRestaurantProfile(
        @Path("company_code") companyCode: String,
        @Body profile: RestaurantProfile,
        @Header("X-Tenant-ID") tenantId: String
    ): Int

    @POST("company/addCompany")
    suspend fun addRestaurantProfile(
        @Body profile: RestaurantProfile,
        @Header("X-Tenant-ID") tenantId: String
    ): Response<RestaurantProfile>

    /**
     * GeneralSettings Management
     */

    @GET("settings/generalSetting/getAllGeneralSetting")
    suspend fun getGeneralSettings(@Header("X-Tenant-ID") tenantId: String): Response<List<GeneralSettings>>

    @PUT("settings/generalSetting/updateSetting/{id}")
    suspend fun updateGeneralSettings(
        @Path("id") id: Long, @Body settings: GeneralSettings,
        @Header("X-Tenant-ID") tenantId: String
    ): Int

    /**
     * InventorySettings Management
     */

    @GET("settings/inventorySetting/getAllInventorySetting")
    suspend fun getInventorySettings(@Header("X-Tenant-ID") tenantId: String): Response<List<InventorySettings>>

    @PUT("settings/inventorySetting/updateInventorySetting/{id}")
    suspend fun updateInventorySettings(
        @Path("id") id: Long,
        @Body settings: InventorySettings,
        @Header("X-Tenant-ID") tenantId: String
    ): Response<Int>

    /**
     * InvTransaction Management
     */

    @GET("inv-transactions/checkExistsByName")
    suspend fun checkInvTransactionExists(
        @Query("name") name: String,
        @Header("X-Tenant-ID") tenantId: String
    ): Response<ApiResponse<Boolean>>

    @GET("inv-transactions/getAll")
    suspend fun getAllInvTransactions(@Header("X-Tenant-ID") tenantId: String): List<InvTransactionResponse>

    @POST("inv-transactions/add")
    suspend fun addInvTransaction(
        @Body request: InvTransactionRequest,
        @Header("X-Tenant-ID") tenantId: String
    ): Response<InvTransactionResponse>

    @PUT("inv-transactions/update/{id}")
    suspend fun updateInvTransaction(
        @Path("id") id: String,
        @Body request: InvTransactionRequest,
        @Header("X-Tenant-ID") tenantId: String
    ): Response<InvTransactionResponse>

    @DELETE("inv-transactions/delete/{id}")
    suspend fun deleteInvTransaction(
        @Path("id") id: String,
        @Header("X-Tenant-ID") tenantId: String
    ): Response<Void>


    /**
     * InvTransactionSettings Management
     */

    @GET("inv-transaction-settings/checkExistsByName/{transactionId}")
    suspend fun checkInvTransactionSettingExists(
        @Path("transactionId") transactionId: String,
        @Query("name") name: String,
        @Header("X-Tenant-ID") tenantId: String
    ): Response<ApiResponse<Boolean>>

    @GET("inv-transaction-settings/getAll")
    suspend fun getAllInvTransactionSettings(@Header("X-Tenant-ID") tenantId: String): List<InvTransactionSettingsResponse>

    @POST("inv-transaction-settings/add")
    suspend fun addInvTransactionSetting(
        @Body request: InvTransactionSettingsRequest,
        @Header("X-Tenant-ID") tenantId: String
    ): Response<InvTransactionSettingsResponse>

    @PUT("inv-transaction-settings/update/{id}")
    suspend fun updateInvTransactionSetting(
        @Path("id") id: Long,
        @Body request: InvTransactionSettingsRequest,
        @Header("X-Tenant-ID") tenantId: String
    ): Response<InvTransactionSettingsResponse>

    @DELETE("inv-transaction-settings/delete/{id}")
    suspend fun deleteInvTransactionSetting(
        @Path("id") id: Long,
        @Header("X-Tenant-ID") tenantId: String
    ): Response<Boolean>

    @GET("inv-transaction-settings/getByTransactionId/{transactionId}")
    suspend fun getInvTransactionSettingsByTransactionId(
        @Path("transactionId") transactionId: String,
        @Header("X-Tenant-ID") tenantId: String
    ): List<InvTransactionSettingsResponse>


    /**
     * VoucherSettings Management
     */

    @GET("settings/voucher/checkExistsOrNot")
    suspend fun checkVoucherExists(
        @Query("voucher_name") voucherName: String,
        @Query("counter_id") counterId: String,
        @Query("voucher_type") voucherType: String,
        @Header("X-Tenant-ID") tenantId: String
    ): Response<ApiResponse<Boolean>>

    @GET("settings/voucher/getVoucherByIsActive")
    suspend fun getVouchers(@Header("X-Tenant-ID") tenantId: String): List<TblVoucherResponse>

    @GET("settings/voucher/getVoucher/{voucher_id}")
    suspend fun getVoucherById(
        @Path("voucher_id") id: String,
        @Header("X-Tenant-ID") tenantId: String
    ): TblVoucherResponse

    @POST("settings/voucher/addVoucher")
    suspend fun createVoucher(
        @Body voucher: TblVoucherRequest,
        @Header("X-Tenant-ID") tenantId: String
    ): TblVoucherResponse

    @PUT("settings/voucher/updateVoucher/{voucher_id}")
    suspend fun updateVoucher(
        @Path("voucher_id") id: String,
        @Body voucher: TblVoucherRequest,
        @Header("X-Tenant-ID") tenantId: String
    ): Int

    @DELETE("settings/voucher/deleteVoucherById/{voucher_id}")
    suspend fun deleteVoucher(
        @Path("voucher_id") id: String,
        @Header("X-Tenant-ID") tenantId: String
    ): Int

    @GET("settings/voucher/getVoucherByCounterId/{counter_id}")
    suspend fun getVoucherByCounterId(
        @Path("counter_id") counterId: String,
        @Header("X-Tenant-ID") tenantId: String,
        @Query("type") type: String
    ): Response<TblVoucherResponse>

    @GET("settings/voucher/updateStartingNoByVoucherId/{voucher_id}")
    suspend fun updateStartingNoByVoucherId(
        @Path("voucher_id") voucherId: String,
        @Query("startingNo") startingNo: String,
        @Header("X-Tenant-ID") tenantId: String
    ): Response<Int>

    @GET("settings/voucher/updateBarcodeStartingNoByVoucherId/{voucher_id}")
    suspend fun updateBarcodeStartingNo(
        @Path("voucher_id") voucherId: String,
        @Query("barcodeStartingNo") startingNo: String,
        @Header("X-Tenant-ID") tenantId: String
    ): Response<Int>

    /**
     * VoucherTypeSettings Management
     */

    @GET("settings/voucher/voucherType/checkExistsOrNot/{voucher_type_name}")
    suspend fun checkVoucherTypeExists(
        @Path("voucher_type_name") voucherTypeName: String,
        @Header("X-Tenant-ID") tenantId: String
    ): Response<ApiResponse<Boolean>>

    @GET("settings/voucher/voucherType/getVoucherTypeByIsActive")
    suspend fun getVoucherTypes(
        @Header("X-Tenant-ID") tenantId: String
    ): List<TblVoucherType>

    @GET("settings/voucher/voucherType/getVoucherType/{voucher_Type_id}")
    suspend fun getVoucherTypeById(
        @Path("voucher_Type_id") id: Int,
        @Header("X-Tenant-ID") tenantId: String
    ): TblVoucherType

    @POST("settings/voucher/voucherType/addVoucherType")
    suspend fun createVoucherType(
        @Body voucherType: TblVoucherType,
        @Header("X-Tenant-ID") tenantId: String
    ): TblVoucherType

    @PUT("settings/voucher/voucherType/updateVoucherType/{voucher_Type_id}")
    suspend fun updateVoucherType(
        @Path("voucher_Type_id") id: Long,
        @Body voucherType: TblVoucherType,
        @Header("X-Tenant-ID") tenantId: String
    ): Int

    @DELETE("settings/voucher/voucherType/deleteVoucherTypeById/{voucher_Type_id}")
    suspend fun deleteVoucherType(
        @Path("voucher_Type_id") id: Long,
        @Header("X-Tenant-ID") tenantId: String
    ): Int


    /**
     * PrinterSettings Management
     */

    @GET("settings/printer/getPrinterByIsActive")
    suspend fun getPrinters(@Header("X-Tenant-ID") tenantId: String): List<TblPrinterResponse>

    @GET("settings/printer/getPrinter/{printer_id}  ")
    suspend fun getPrinterById(
        @Path("printer_id") id: Int,
        @Header("X-Tenant-ID") tenantId: String
    ): TblPrinterResponse

    @POST("settings/printer/addPrinter")
    suspend fun createPrinter(
        @Body printer: Printer,
        @Header("X-Tenant-ID") tenantId: String
    ): TblPrinterResponse

    @PUT("settings/printer/updatePrinter/{printer_id}")
    suspend fun updatePrinter(
        @Path("printer_id") id: Long,
        @Body printer: Printer,
        @Header("X-Tenant-ID") tenantId: String
    ): Int

    @DELETE("settings/printer/deletePrinterById/{printer_id}")
    suspend fun deletePrinter(
        @Path("printer_id") id: Long,
        @Header("X-Tenant-ID") tenantId: String
    ): Int

    /**
     * Print Templates & Print Settings (document/invoice print designer)
     */

    @GET("printer/templates")
    suspend fun getDocumentTemplates(
        @Query("templateType") templateType: String?,
        @Header("X-Tenant-ID") tenantId: String
    ): List<DocumentTemplate>

    @GET("printer/templates/{id}")
    suspend fun getDocumentTemplateById(
        @Path("id") id: Long,
        @Header("X-Tenant-ID") tenantId: String
    ): DocumentTemplate

    @POST("printer/templates")
    suspend fun createDocumentTemplate(
        @Body template: DocumentTemplate,
        @Header("X-Tenant-ID") tenantId: String
    ): DocumentTemplate

    @PUT("printer/templates/{id}")
    suspend fun updateDocumentTemplate(
        @Path("id") id: Long,
        @Body template: DocumentTemplate,
        @Header("X-Tenant-ID") tenantId: String
    ): DocumentTemplate

    @DELETE("printer/templates/{id}")
    suspend fun deleteDocumentTemplate(
        @Path("id") id: Long,
        @Header("X-Tenant-ID") tenantId: String
    ): Response<Unit>

    @GET("printer/print-settings")
    suspend fun getPrintSettingsList(
        @Header("X-Tenant-ID") tenantId: String
    ): List<PrintSettings>

    @GET("printer/print-settings/{id}")
    suspend fun getPrintSettingsById(
        @Path("id") id: Long,
        @Header("X-Tenant-ID") tenantId: String
    ): PrintSettings

    @POST("printer/print-settings")
    suspend fun createPrintSettings(
        @Body settings: PrintSettings,
        @Header("X-Tenant-ID") tenantId: String
    ): PrintSettings

    @PUT("printer/print-settings/{id}")
    suspend fun updatePrintSettings(
        @Path("id") id: Long,
        @Body settings: PrintSettings,
        @Header("X-Tenant-ID") tenantId: String
    ): PrintSettings

    @DELETE("printer/print-settings/{id}")
    suspend fun deletePrintSettings(
        @Path("id") id: Long,
        @Header("X-Tenant-ID") tenantId: String
    ): Response<Unit>


    /**
     * Kitchen Category Management
     */

    /**
     * Form column layout settings
     */
    @GET("form-settings/getAll")
    suspend fun getAllFormSettings(
        @Header("X-Tenant-ID") tenantId: String
    ): Response<List<FormSettings>>

    @GET("form-settings/getByFormName/{formName}")
    suspend fun getFormSettingsByFormName(
        @Path("formName") formName: String,
        @Header("X-Tenant-ID") tenantId: String
    ): Response<List<FormSettings>>

    @POST("form-settings/createFormSettings")
    suspend fun createFormSettings(
        @Body formSettings: FormSettings,
        @Header("X-Tenant-ID") tenantId: String
    ): Response<FormSettings>

    @PUT("form-settings/updateFormSettings/{id}")
    suspend fun updateFormSettings(
        @Path("id") id: Long,
        @Body formSettings: FormSettings,
        @Header("X-Tenant-ID") tenantId: String
    ): Response<Int>

    @DELETE("form-settings/deleteFormSettingsById/{id}")
    suspend fun deleteFormSettingsById(
        @Path("id") id: Long,
        @Header("X-Tenant-ID") tenantId: String
    ): Response<Int>

    @DELETE("form-settings/deleteFormSettingsByFormName/{formName}")
    suspend fun deleteFormSettingsByFormName(
        @Path("formName") formName: String,
        @Header("X-Tenant-ID") tenantId: String
    ): Response<Int>

    /**
     * Configuration Management
     */
    @GET("configuration/getAll")
    suspend fun getAllConfigurations(
        @Header("X-Tenant-ID") tenantId: String
    ): Response<List<TblConfiguration>>

    @GET("configuration/getByFormName/{formName}")
    suspend fun getConfigurationsByFormName(
        @Path("formName") formName: String,
        @Header("X-Tenant-ID") tenantId: String
    ): Response<List<TblConfiguration>>

    @POST("configuration/createConfiguration")
    suspend fun createConfiguration(
        @Body configuration: TblConfiguration,
        @Header("X-Tenant-ID") tenantId: String
    ): Response<TblConfiguration>

    @PUT("configuration/updateConfiguration/{id}")
    suspend fun updateConfiguration(
        @Path("id") id: Long,
        @Body updated: TblConfiguration,
        @Header("X-Tenant-ID") tenantId: String
    ): Response<Int>

    @DELETE("configuration/deleteConfigurationById/{id}")
    suspend fun deleteConfigurationById(
        @Path("id") id: Long,
        @Header("X-Tenant-ID") tenantId: String
    ): Response<Int>

    /**
     * Form Settings Data (TblSettings) Management
     */
    @GET("settings/getAll")
    suspend fun getAllTblSettings(
        @Header("X-Tenant-ID") tenantId: String
    ): Response<List<TblSettings>>

    @GET("settings/getByFormName/{formName}")
    suspend fun getTblSettingsByFormName(
        @Path("formName") formName: String,
        @Header("X-Tenant-ID") tenantId: String
    ): Response<List<TblSettings>>

    @POST("settings/createSettings")
    suspend fun createTblSettings(
        @Body settings: TblSettings,
        @Header("X-Tenant-ID") tenantId: String
    ): Response<TblSettings>

    @PUT("settings/updateSettings/{id}")
    suspend fun updateTblSettings(
        @Path("id") id: Long,
        @Body updated: TblSettings,
        @Header("X-Tenant-ID") tenantId: String
    ): Response<Int>

    @DELETE("settings/deleteSettingsById/{id}")
    suspend fun deleteTblSettingsById(
        @Path("id") id: Long,
        @Header("X-Tenant-ID") tenantId: String
    ): Response<Int>

    @GET("settings/kitchenCategory/getKitchenCategoryByIsActive")
    suspend fun getAllKitchenCategories(
        @Header("X-Tenant-ID") tenantId: String
    ): Response<List<KitchenCategory>>

    @GET("settings/kitchenCategory/getKitchenCategory/{kitchen_cat_id}")
    suspend fun getKitchenCategoryById(
        @Path("kitchen_cat_id") id: Int,
        @Header("X-Tenant-ID") tenantId: String
    ): Response<KitchenCategory>

    @POST("settings/kitchenCategory/addKitchenCategory")
    suspend fun createKitchenCategory(
        @Body kitchenCategory: KitchenCategory,
        @Header("X-Tenant-ID") tenantId: String
    ): Response<KitchenCategory>

    @PUT("settings/kitchenCategory/updateKitchenCategory/{kitchen_cat_id}")
    suspend fun updateKitchenCategory(
        @Path("kitchen_cat_id") id: Long,
        @Body kitchenCategory: KitchenCategory,
        @Header("X-Tenant-ID") tenantId: String
    ): Response<Int>

    @DELETE("settings/kitchenCategory/deleteKitchenCategoryById/{kitchen_cat_id}")
    suspend fun deleteKitchenCategory(
        @Path("kitchen_cat_id") id: Long,
        @Header("X-Tenant-ID") tenantId: String
    ): Response<Int>




    /**
     * Customers Management
     */

    @GET("customer/checkExistsOrNot/{contact_no}")
    suspend fun checkCustomerExists(
        @Path("contact_no") contactNo: String,
        @Header("X-Tenant-ID") tenantId: String
    ): Response<ApiResponse<Boolean>>

    @GET("customer/getCustomerByIsActive")
    suspend fun getAllCustomers(@Header("X-Tenant-ID") tenantId: String): Response<List<TblCustomer>>

    @POST("customer/addCustomer")
    suspend fun createCustomer(
        @Body customer: TblCustomer,
        @Header("X-Tenant-ID") tenantId: String
    ): Response<TblCustomer>

    @PUT("customer/updateCustomer/{customer_id}")
    suspend fun updateCustomer(
        @Path("customer_id") id: String,
        @Body customer: TblCustomer,
        @Header("X-Tenant-ID") tenantId: String
    ): Response<TblCustomer>

    @DELETE("customer/deleteCustomerById/{customer_id}")
    suspend fun deleteCustomer(
        @Path("customer_id") id: String,
        @Header("X-Tenant-ID") tenantId: String
    ): Response<Unit>

    /**
     * Customer, employee, billnoid, and GST transaction detail management
     */

    @POST("customer-details/createCustomerDetails")
    suspend fun createCustomerDetails(
        @Body details: CustomerDetails,
        @Header("X-Tenant-ID") tenantId: String
    ): Response<CustomerDetails>

    @POST("emp-details/createEmpDetails")
    suspend fun createEmpDetails(
        @Body details: EmpDetails,
        @Header("X-Tenant-ID") tenantId: String
    ): Response<EmpDetails>

    @POST("gst-details/createGstDetails")
    suspend fun createGstDetails(
        @Body details: GstDetails,
        @Header("X-Tenant-ID") tenantId: String
    ): Response<GstDetails>

    @POST("billnoid/addBillNoId")
    suspend fun createBillNoId(
        @Body billNoId: TblBillnoid,
        @Header("X-Tenant-ID") tenantId: String
    ): Response<TblBillnoid>

    /**
     * TblBillAmount Management (billAmount)
     */
    @GET("billAmount")
    suspend fun getAllBillAmounts(
        @Header("X-Tenant-ID") tenantId: String
    ): Response<List<TblBillAmount>>

    @GET("billAmount/{billnoid}")
    suspend fun getBillAmountById(
        @Path("billnoid") billnoid: String,
        @Header("X-Tenant-ID") tenantId: String
    ): Response<TblBillAmount>

    @POST("billAmount")
    suspend fun createBillAmount(
        @Body billAmount: TblBillAmount,
        @Header("X-Tenant-ID") tenantId: String
    ): Response<TblBillAmount>

    @PUT("billAmount/{billnoid}")
    suspend fun updateBillAmount(
        @Path("billnoid") billnoid: String,
        @Body billAmount: TblBillAmount,
        @Header("X-Tenant-ID") tenantId: String
    ): Response<TblBillAmount>

    @DELETE("billAmount/{billnoid}")
    suspend fun deleteBillAmount(
        @Path("billnoid") billnoid: String,
        @Header("X-Tenant-ID") tenantId: String
    ): Response<Void>

    /**
     * Staff Management
     */

    @GET("auth/checkExistsOrNot")
    suspend fun checkStaffExists(
        @Query("staff_name") staffName: String,
        @Header("X-Tenant-ID") tenantId: String
    ): Response<ApiResponse<Boolean>>

    @GET("auth/getStaffByIsActive")
    suspend fun getAllStaff(@Header("X-Tenant-ID") tenantId: String): Response<List<TblStaff>>

    @POST("auth/addStaff")
    suspend fun createStaff(
        @Body staff: TblStaffRequest,
        @Header("X-Tenant-ID") tenantId: String
    ): Response<TblStaff>

    @PUT("auth/updateStaff/{staff_id}")
    suspend fun updateStaff(
        @Path("staff_id") id: String,
        @Body staff: TblStaffRequest,
        @Header("X-Tenant-ID") tenantId: String
    ): Response<Int>

    @DELETE("auth/deleteStaffById/{staff_id}")
    suspend fun deleteStaff(
        @Path("staff_id") id: String,
        @Header("X-Tenant-ID") tenantId: String
    ): Response<Unit>

    /**
     * Unit Management
     */

    @GET("settings/unit/checkExistsOrNot")
    suspend fun checkUnitExists(
        @Query("unit_name") unitName: String,
        @Header("X-Tenant-ID") tenantId: String
    ): Response<ApiResponse<Boolean>>

    @GET("settings/unit/getUnitsByIsActive")
    suspend fun getAllUnits(@Header("X-Tenant-ID") tenantId: String): Response<List<TblUnit>>

    @GET("settings/unit/getUnit/{unit_id}")
    suspend fun getUnitById(
        @Path("unit_id") id: String,
        @Header("X-Tenant-ID") tenantId: String
    ): Response<TblUnit>

    @POST("settings/unit/addUnit")
    suspend fun createUnit(
        @Body unit: TblUnit,
        @Header("X-Tenant-ID") tenantId: String
    ): Response<TblUnit>

    @PUT("settings/unit/updateUnit/{unit_id}")
    suspend fun updateUnit(
        @Path("unit_id") id: String,
        @Body unit: TblUnit,
        @Header("X-Tenant-ID") tenantId: String
    ): Response<Int>

    @DELETE("settings/unit/deleteUnitById/{unit_id}")
    suspend fun deleteUnit(
        @Path("unit_id") id: String,
        @Header("X-Tenant-ID") tenantId: String
    ): Response<Int>

    /**
     * Employee ID Management
     */

    @GET("emp-ids/getAll")
    suspend fun getAllEmpIds(
        @Header("X-Tenant-ID") tenantId: String
    ): Response<List<EmpId>>

    @GET("emp-ids/getEmpIdById/{id}")
    suspend fun getEmpIdById(
        @Path("id") id: String,
        @Header("X-Tenant-ID") tenantId: String
    ): Response<EmpId>

    @POST("emp-ids/createEmpId")
    suspend fun createEmpId(
        @Body empId: EmpId,
        @Header("X-Tenant-ID") tenantId: String
    ): Response<EmpId>

    @PUT("emp-ids/updateByEmpiId/{id}")
    suspend fun updateEmpId(
        @Path("id") id: String,
        @Body empId: EmpId,
        @Header("X-Tenant-ID") tenantId: String
    ): Response<EmpId>

    @DELETE("emp-ids/deleteByEmpId/{id}")
    suspend fun deleteEmpId(
        @Path("id") id: String,
        @Header("X-Tenant-ID") tenantId: String
    ): Response<Unit>

    /**
     * Customer Group Management
     */

    @GET("customer-groups/getAll")
    suspend fun getAllCustomerGroups(
        @Header("X-Tenant-ID") tenantId: String
    ): Response<List<CustomerGroup>>

    @GET("customer-groups/getNextCustomerGroupCode")
    suspend fun getNextCustomerGroupCode(
        @Header("X-Tenant-ID") tenantId: String
    ): Response<Map<String, String>>

    @GET("customer-groups/getByCustomerGroupId/{id}")
    suspend fun getCustomerGroupById(
        @Path("id") id: String,
        @Header("X-Tenant-ID") tenantId: String
    ): Response<CustomerGroup>

    @POST("customer-groups/createCustomerGroup")
    suspend fun createCustomerGroup(
        @Body customerGroup: CustomerGroup,
        @Header("X-Tenant-ID") tenantId: String
    ): Response<CustomerGroup>

    @PUT("customer-groups/updateByCustomerGroupId/{id}")
    suspend fun updateCustomerGroup(
        @Path("id") id: String,
        @Body customerGroup: CustomerGroup,
        @Header("X-Tenant-ID") tenantId: String
    ): Response<CustomerGroup>

    @DELETE("customer-groups/deleteByCustomerGroupId/{id}")
    suspend fun deleteCustomerGroup(
        @Path("id") id: String,
        @Header("X-Tenant-ID") tenantId: String
    ): Response<Unit>

    @GET("customer-groups/checkExistsOrNot")
    suspend fun checkCustomerGroupExists(
        @Query("group_name") groupName: String,
        @Header("X-Tenant-ID") tenantId: String
    ): Response<ApiResponse<Boolean>>

    /**
     * Register Management
     */

    @POST("companyMaster/createCompanyMaster")
    suspend fun registerCompany(
        @Body registrationRequest: RegistrationRequest,
        @Header("X-Tenant-ID") tenantId: String
    ): Response<Registration>

    @GET("companyMaster/getCompanyCodeForInv")
    suspend fun getCompanyCode(@Header("X-Tenant-ID") tenantId: String): Response<Map<String, String>>

    /**
     * Reset Data Management
     */

    @POST("settings/reset")
    suspend fun resetData(@Header("X-Tenant-ID") tenantId: String): Response<ApiResponse<Boolean>>


    @GET("inventory-report/getGstDocs")
    suspend fun getGstDocs(
        @Header("X-Tenant-ID") tenantId: String,
        @Query("fromDate") fromDate: String,
        @Query("toDate") toDate: String
    ): Response<List<GSTRDOCS>>

    /**
     * Ledger Management
     */

    @GET("master/ledger/getLedgersByIsActive")
    suspend fun getAllLedgers(
        @Header("X-Tenant-ID") tenantId: String
    ): Response<List<TblLedgerDetails>>

    @POST("master/ledger/addLedger")
    suspend fun createLedger(
        @Body ledger: TblLedgerRequest,
        @Header("X-Tenant-ID") tenantId: String
    ): Response<TblLedgerDetails>

    @PUT("master/ledger/updateLedger/{ledger_id}")
    suspend fun updateLedger(
        @Path("ledger_id") id: String,
        @Body ledger: TblLedgerRequest,
        @Header("X-Tenant-ID") tenantId: String
    ): Response<Boolean>

    @DELETE("master/ledger/deleteLedger/{ledger_id}")
    suspend fun deleteLedger(
        @Path("ledger_id") id: String,
        @Header("X-Tenant-ID") tenantId: String
    ): Response<ResponseBody>

    @GET("master/ledger/getLedgerByName")
    suspend fun getLedgerByName(
        @Query("ledger_name") ledgerName: String,
        @Header("X-Tenant-ID") tenantId: String
    ): Response<TblLedgerDetails>

    @GET("master/ledger/getMaxOrderBy")
    suspend fun getLedgerMaxOrderBy(
        @Header("X-Tenant-ID") tenantId: String
    ): Response<Map<String, Long>>


    @GET("master/ledger/checkExistsOrNot")
    suspend fun checkExistsOrNot(
        @Query("ledgerName") ledgerName: String,
        @Header("X-Tenant-ID") tenantId: String
    ): Response<ApiResponse<Boolean>>

    @GET("master/ledger/findByContactNo/{contact_no}")
    suspend fun findByContactNo(
        @Path("contact_no") contactNo: String,
        @Header("X-Tenant-ID") tenantId: String
    ): Response<TblLedgerDetails>


    /**
     * Group Management
     */

    @GET("master/group/getAllGroups")
    suspend fun getAllGroups(
        @Header("X-Tenant-ID") tenantId: String
    ): Response<List<TblGroupDetails>>

    @GET("master/group/getGroup/{group_id}")
    suspend fun getGroupById(
        @Path("group_id") id: String,
        @Header("X-Tenant-ID") tenantId: String
    ): Response<TblGroupDetails>

    @POST("master/group/addGroup")
    suspend fun createGroup(
        @Body group: TblGroupRequest,
        @Header("X-Tenant-ID") tenantId: String
    ): Response<TblGroupDetails>

    @PUT("master/group/updateGroup/{group_id}")
    suspend fun updateGroup(
        @Path("group_id") id: String,
        @Body group: TblGroupRequest,
        @Header("X-Tenant-ID") tenantId: String
    ): Response<Boolean>

    @DELETE("master/group/deleteGroupById/{group_id}")
    suspend fun deleteGroup(
        @Path("group_id") id: String,
        @Header("X-Tenant-ID") tenantId: String
    ): Response<Boolean>

    @GET("master/group/getMaxOrderBy")
    suspend fun getMaxOrderBy(
        @Header("X-Tenant-ID") tenantId: String
    ): Response<Map<String, Long>>

    @GET("master/group/checkExistsOrNot")
    suspend fun checkExistsOrNotGroup(
        @Query("groupName") groupName: String,
        @Header("X-Tenant-ID") tenantId: String
    ): Response<ApiResponse<Boolean>>


    /**
     * BankDetails Management
     */

    @GET("master/bankDetails/getBankDetailsByIsActive")
    suspend fun getAllBankDetails(
        @Header("X-Tenant-ID") tenantId: String
    ): Response<List<TblBankDetails>>

    @POST("master/bankDetails/addBankDetails")
    suspend fun createBankDetails(
        @Body bankDetails: TblBankDetails,
        @Header("X-Tenant-ID") tenantId: String
    ): Response<TblBankDetails>

    @PUT("master/bankDetails/updateBankDetails/{bank_details_id}")
    suspend fun updateBankDetails(
        @Path("bank_details_id") id: Long,
        @Body bankDetails: TblBankDetails,
        @Header("X-Tenant-ID") tenantId: String
    ): Response<Int>

    @DELETE("master/bankDetails/deleteBankDetailsById/{bank_details_id}")
    suspend fun deleteBankDetails(
        @Path("bank_details_id") id: Long,
        @Header("X-Tenant-ID") tenantId: String
    ): Response<ResponseBody>

    @GET("master/bankDetails/getBankDetailsByLedgerId/{ledger_name}")
    suspend fun getBankDetailsByLedgerId(
        @Path("ledger_name") ledgerName: String,
        @Header("X-Tenant-ID") tenantId: String
    ): Response<TblBankDetails>

    /**
     * GroupNature Management
     */

    @GET("master/group/getGroupNatureByIsActive")
    suspend fun getGroupNatures(
        @Header("X-Tenant-ID") tenantId: String
    ): Response<List<TblGroupNature>>


    /**
     * LedgerDetails Management
     */

    @GET("ledger/transaction/getLedgerDetailsId")
    suspend fun getLedgerdetails(
        @Header("X-Tenant-ID") tenantId: String,
        @Query("fromDate") fromDate: String,
        @Query("toDate") toDate: String
    ): Response<List<TblLedgerDetailsIdResponse>>

    @POST("ledger/transaction/addLedgerDetailsId")
    suspend fun addLedgerDetails(
        @Body ledgerDetails: TblLedgerDetailIdRequest,
        @Header("X-Tenant-ID") tenantId: String
    ): Response<TblLedgerDetailsIdResponse>

    @POST("ledger/transaction/insertSingleLedgerDetails")
    suspend fun insertSingleLedgerDetails(
        @Body ledgerDetails: List<TblLedgerDetailIdRequest>,
        @Header("X-Tenant-ID") tenantId: String
    ): Response<List<TblLedgerDetailsIdResponse>>

    @GET("ledger/transaction/getLedgerDetailsById/{ledger_details_id}")
    suspend fun getLedgerDetailsById(
        @Path("ledger_details_id") ledgerDetailId: Long,
        @Header("X-Tenant-ID") tenantId: String
    ): Response<TblLedgerDetailsIdResponse>

    @PUT("ledger/transaction/updateLedgerDetails/{ledger_details_id}")
    suspend fun updateLedgerDetails(
        @Path("ledger_details_id") ledgerDetailId: Long,
        @Body ledgerDetails: TblLedgerDetailIdRequest,
        @Header("X-Tenant-ID") tenantId: String
    ): Response<Int>

    @DELETE("ledger/transaction/deleteLedgerDetails/{ledger_details_id}")
    suspend fun deleteLedgerDetails(
        @Path("ledger_details_id") ledgerId: Long,
        @Header("X-Tenant-ID") tenantId: String
    ): Response<Int>

    @GET("ledger/transaction/getEntryNoByCounterId/{counterId}/{voucherType}")
    suspend fun getEntryNo(
        @Path("counterId") counterId: String,
        @Path("voucherType") voucherType: String,
        @Header("X-Tenant-ID") tenantId: String
    ): Response<Map<String, String>>

    @GET("ledger/transaction/findById/{id}")
    suspend fun getByLedgerId(
        @Path("id") ledgerId: String,
        @Header("X-Tenant-ID") tenantId: String,
        @Query("fromDate") fromDate: String,
        @Query("toDate") toDate: String
    ): Response<List<TblLedgerDetailsIdResponse>>

    @POST("ledger/transaction/addAllLedgerDetailsId")
    suspend fun saveAllLedgerDetails(
        @Body ledgerDetails: List<TblLedgerDetailIdRequest>,
        @Header("X-Tenant-ID") tenantId: String
    ): Response<Boolean>

    @POST("ledger/transaction/updateAllLedgerDetailsId")
    suspend fun updateAllLedgerDetails(
        @Body ledgerDetails: List<TblLedgerDetailIdRequest>,
        @Header("X-Tenant-ID") tenantId: String
    ): Response<Boolean>

    @GET("ledger/transaction/getLedgerDetailsByEntryNo/{entry_no}")
    suspend fun getLedgerDetailsByEntryNo(
        @Path("entry_no") entryNo: String,
        @Header("X-Tenant-ID") tenantId: String
    ): Response<List<TblLedgerDetailsIdResponse>>

    @DELETE("ledger/transaction/deleteByEntryNo/{entry_no}")
    suspend fun deleteByEntryNo(
        @Path("entry_no") entryNo: String,
        @Header("X-Tenant-ID") tenantId: String
    ): Response<Int>

    @GET("ledger/transaction/getOpeningBalance/{fromDate}/{ledger_id}")
    suspend fun getOpeningBalance(
        @Path("fromDate") counterId: String,
        @Path("ledger_id") voucherType: String,
        @Header("X-Tenant-ID") tenantId: String
    ): Response<Map<String, Double>>

    @GET("ledger/transaction/getDayBookEntries")
    suspend fun getDayBook(
        @Header("X-Tenant-ID") tenantId: String,
        @Query("fromDate") fromDate: String,
        @Query("toDate") toDate: String
    ): Response<List<TblLedgerDetailsIdResponse>>

    @GET("ledger/transaction/findByPartyId/{ledger_id}")
    suspend fun getByPartyId(
        @Path("ledger_id") ledgerId: Long,
        @Header("X-Tenant-ID") tenantId: String,
        @Query("fromDate") fromDate: String,
        @Query("toDate") toDate: String
    ): Response<List<TblLedgerDetailsIdResponse>>

    /**
     * OTP Management
     */

    @POST("notify/sendMailOtp")
    suspend fun sendMailOtp(
        @Query("to") mailId: String,
        @Query("msg") otp: String,
        @Header("X-Tenant-ID") tenantId: String
    ): Response<ResponseBody>

    /**
     * Customer Info Management
     */

    @GET("customerInfocustomerInfo/getAll")
    suspend fun getAllCustomerInfo(
        @Header("X-Tenant-ID") tenantId: String
    ): List<TblCustomerInfoResponse>

    @GET("customerInfo/{id}")
    suspend fun getCustomerInfoById(
        @Path("id") id: Long,
        @Header("X-Tenant-ID") tenantId: String
    ): Response<TblCustomerInfoResponse>

    @GET("customerInfo/active/{id}")
    suspend fun getActiveCustomerInfoById(
        @Path("id") id: Long,
        @Header("X-Tenant-ID") tenantId: String
    ): Response<TblCustomerInfoResponse>

    @GET("customerInfo/active/customer/{customerId}")
    suspend fun getActiveCustomerInfoByCustomerId(
        @Path("customerId") customerId: String,
        @Header("X-Tenant-ID") tenantId: String
    ): Response<TblCustomerInfoResponse>

    @POST("customerInfo/create")
    suspend fun createCustomerInfo(
        @Body customerInfoRequest: TblCustomerInfoRequest,
        @Header("X-Tenant-ID") tenantId: String
    ): Response<TblCustomerInfoResponse>

    @PUT("customerInfo/update")
    suspend fun updateCustomerInfo(
        @Body customerInfoRequest: TblCustomerInfoRequest,
        @Header("X-Tenant-ID") tenantId: String
    ): Response<Int>

    @GET("customer/searchByMobile")
    suspend fun searchByMobile(
        @Query("mobile_no") mobile: String,
        @Header("X-Tenant-ID") tenantId: String
    ): Response<TblCustomer>


    /**
     * Inventory Management
     */

    @PUT("itemMaster/updateStockMinus/{id}/{qty}")
    suspend fun updateStockMinus(
        @Path("id") id: String,
        @Path("qty") qty: Double,
        @Header("X-Tenant-ID") tenantId: String
    ): Response<Int>

    @POST("itemDetails/createBulkItemDetails")
    suspend fun createBulkItemDetails(
        @Body itemDetails: List<TblItemDetailsRequest>,
        @Header("X-Tenant-ID") tenantId: String
    ): Response<List<TblItemDetailsResponse>>

    @GET("itemDetails/getAllItemDetailsByMemberId")
    suspend fun getAllItemDetailsByMemberId(
        @Query("memberId") memberId: String,
        @Header("X-Tenant-ID") tenantId: String
    ): Response<List<TblItemDetailsResponse>>

    @PUT("itemDetails/updateItemDetails/{id}")
    suspend fun updateItemDetails(
        @Path("id") id: Long,
        @Body itemDetails: TblItemDetailsRequest,
        @Header("X-Tenant-ID") tenantId: String
    ): Response<Int>

    @DELETE("itemDetails/delete/{id}")
    suspend fun deleteItemDetails(
        @Path("id") id: Long,
        @Header("X-Tenant-ID") tenantId: String
    ): Response<Int>

    @GET("itemMaster/findByItemId/{id}")
    suspend fun getItemMasterById(
        @Path("id") id: String,
        @Header("X-Tenant-ID") tenantId: String
    ): Response<TblItemMasterResponse>

    @GET("itemMaster/findByIsActive")
    suspend fun findByIsActive(
        @Header("X-Tenant-ID") tenantId: String
    ): Response<List<TblItemMasterResponse>>

    @GET("itemMaster/findById/{id}")
    suspend fun getItemMaster(
        @Path("id") id: String,
        @Header("X-Tenant-ID") tenantId: String
    ): Response<TblItemMasterResponse>

    @GET("itemMaster/findByItemId/{id}")
    suspend fun findByItemId(
        @Path("id") id: String,
        @Header("X-Tenant-ID") tenantId: String
    ): Response<TblItemMasterResponse?>

    @GET("itemMaster/findAll")
    suspend fun getAllItemMaster(
        @Header("X-Tenant-ID") tenantId: String
    ): Response<List<TblItemMasterResponse>>

    @POST("itemMaster/createItemMaster")
    suspend fun createItemMaster(
        @Body request: TblItemMasterRequest,
        @Header("X-Tenant-ID") tenantId: String
    ): Response<TblItemMasterResponse>

    @POST("itemMaster/createBulkItemMaster")
    suspend fun createBulkItemMaster(
        @Body requests: List<TblItemMasterRequest>,
        @Header("X-Tenant-ID") tenantId: String
    ): Response<List<TblItemMasterResponse>>

    @PUT("itemMaster/updateBulkItemMaster")
    suspend fun updateBulkItemMaster(
        @Body requests: List<TblItemMasterRequest>,
        @Header("X-Tenant-ID") tenantId: String
    ): Response<List<TblItemMasterResponse>>

    @PUT("itemMaster/updateItemMaster/{id}")
    suspend fun updateItemMaster(
        @Path("id") id: String,
        @Body request: TblItemMasterRequest,
        @Header("X-Tenant-ID") tenantId: String
    ): Response<Int>

    @DELETE("itemMaster/deleteItemMaster/{id}")
    suspend fun deleteItemMaster(
        @Path("id") id: Long,
        @Header("X-Tenant-ID") tenantId: String
    ): Response<Int>


    @GET("itemMaster/checkItemExistsOrNot/{id}")
    suspend fun checkItemExistsOrNot(
        @Path("id") id: String,
        @Header("X-Tenant-ID") tenantId: String
    ): Response<ApiResponse<Boolean>>

    @PUT("itemMaster/updateItemQtyPurchase/{id}")
    suspend fun updateItemQtyPurchase(
        @Path("id") id: String,
        @Body request: TblItemMasterPurchase,
        @Header("X-Tenant-ID") tenantId: String
    ): Response<Int>

    @PUT("itemMaster/updateByItemId/{id}")
    suspend fun updateByItemId(
        @Path("id") id: String,
        @Body request: TblItemMasterPurchase,
        @Header("X-Tenant-ID") tenantId: String
    ): Response<Int>

    @PUT("itemMaster/updateByItemId1/{id}")
    suspend fun updateByItemId1(
        @Path("id") id: String,
        @Body request: TblItemMasterPurchase,
        @Header("X-Tenant-ID") tenantId: String
    ): Response<Int>

    @PUT("itemMaster/updateByItemId2/{id}")
    suspend fun updateByItemId2(
        @Path("id") id: String,
        @Body request: TblItemMasterPurchase,
        @Header("X-Tenant-ID") tenantId: String
    ): Response<Int>

    /**
     * Unit Conversion Management
     */

    @GET("settings/unitConversion/findByUnitId/{unitId}")
    suspend fun getUnitConversionByUnitId(
        @Path("unitId") unitId: String,
        @Header("X-Tenant-ID") tenantId: String
    ): Response<List<TblUnitConversionResponse>>

    @POST("settings/unitConversion/create")
    suspend fun createUnitConversion(
        @Body request: TblUnitConversionRequest,
        @Header("X-Tenant-ID") tenantId: String
    ): Response<TblUnitConversionResponse>

    @PUT("settings/unitConversion/update/{unitConvId}")
    suspend fun updateUnitConversion(
        @Path("unitConvId") id: Long,
        @Body request: TblUnitConversionRequest,
        @Header("X-Tenant-ID") tenantId: String
    ): Response<TblUnitConversionResponse>

    @DELETE("settings/unitConversion/delete/{unitConvId}")
    suspend fun deleteUnitConversion(
        @Path("unitConvId") id: Long,
        @Header("X-Tenant-ID") tenantId: String
    ): Response<Boolean>

    @GET("settings/unitConversion/findAllActive")
    suspend fun findAllActiveUnitConversions(
        @Header("X-Tenant-ID") tenantId: String
    ): Response<List<TblUnitConversionResponse>>

    @GET("settings/unitConversion/findByItemId/{itemId}")
    suspend fun getUnitConversionByItemId(
        @Path("itemId") itemId: Long,
        @Header("X-Tenant-ID") tenantId: String
    ): Response<TblUnitConversionResponse?>

    /**
     * TmpItemMaster Management
     */

    @POST("tmp-item-master/create")
    suspend fun createTmpItemMaster(
        @Body request: TblTmpItemMasterRequest,
        @Header("X-Tenant-ID") tenantId: String
    ): TblTmpItemMasterResponse

    @GET("tmp-item-master/getTmpItemMastersByOrderId/order")
    suspend fun getTmpItemsByOrderId(
        @Query("orderId") orderId: String,
        @Header("X-Tenant-ID") tenantId: String
    ): List<TblTmpItemMasterResponse>

    @GET("tmp-item-master/getTmpItemMasterByOrderIdAndItemId/order/item/{itemId}")
    suspend fun getTmpItemByOrderAndItem(
        @Query("orderId") orderId: String,
        @Path("itemId") itemId: String,
        @Header("X-Tenant-ID") tenantId: String
    ): TblTmpItemMasterResponse

    @PUT("tmp-item-master/updateTmpItemMaster/{tmpItemMasterId}")
    suspend fun updateTmpItemMaster(
        @Path("tmpItemMasterId") id: Long,
        @Body request: TblTmpItemMasterRequest,
        @Header("X-Tenant-ID") tenantId: String
    ): TblTmpItemMasterResponse

    @DELETE("tmp-item-master/deleteByOrderId/order")
    suspend fun deleteByOrderId(
        @Query("orderId") orderId: String,
        @Header("X-Tenant-ID") tenantId: String
    ): Int

    @DELETE("tmp-item-master/deleteByOrderIdAndItemId/order/item/{itemId}")
    suspend fun deleteByOrderIdAndItemId(
        @Query("orderId") orderId: String,
        @Path("itemId") itemId: String,
        @Header("X-Tenant-ID") tenantId: String
    ): Int

    @PUT("tmp-item-master/updateTmpItemMasterQty/order/item/{itemId}/qty")
    suspend fun updateQty(
        @Query("orderId") orderId: String,
        @Path("itemId") itemId: String,
        @Query("qty") qty: Double,
        @Header("X-Tenant-ID") tenantId: String
    ): Int

    @GET("tmp-item-master/checkOrderIdAndItemId/order/item/{itemId}")
    suspend fun checkExists(
        @Query("orderId") orderId: String,
        @Path("itemId") itemId: String,
        @Header("X-Tenant-ID") tenantId: String
    ): ApiResponse<Boolean>

    @GET("tmp-item-master/checkOrderIdAndItemIdAndBatchId/order/item/{itemId}/batch/{batchId}")
    suspend fun checkOrderIdAndItemIdAndBatchId(
        @Query("orderId") orderId: String,
        @Path("itemId") itemId: String,
        @Path("batchId") batchId: String,
        @Header("X-Tenant-ID") tenantId: String
    ): Response<ApiResponse<Boolean>>


    @GET("tmp-item-master/sumTmpQtyByItemIdAndBatchId/item/{itemId}/batch/{batchId}")
    suspend fun sumTmpQtyByItemIdAndBatchId(
        @Path("itemId") itemId: String,
        @Path("batchId") batchId: String,
        @Header("X-Tenant-ID") tenantId: String
    ): Response<Map<String, Double>>

    @GET("tmp-item-master/getTmpItemMasterByOrderIdAndItemIdAndBatchId/order/item/{itemId}/batch}")
    suspend fun getTmpItemMasterByOrderIdAndItemIdAndBatchId(
        @Query("orderId") orderId: String,
        @Path("itemId") itemId: String,
        @Query("batchId") batchId: String,
        @Header("X-Tenant-ID") tenantId: String
    ): Response<TblTmpItemMasterResponse>


    @GET("tmp-item-master/getTmpItemMastersByOrderIdAndBatchId/order/batch")
    suspend fun getTmpItemMastersByOrderIdAndBatchId(
        @Query("orderId") orderId: String,
        @Query("batchId") batchId: String,
        @Header("X-Tenant-ID") tenantId: String
    ): Response<List<TblTmpItemMasterResponse>>


    @PUT("tmp-item-master/updateTmpItemMasterQtyByBatchId/order/item/{itemId}/batch/qty")
    suspend fun updateTmpItemMasterQtyByBatchId(
        @Query("orderId") orderId: String,
        @Path("itemId") itemId: String,
        @Query("batchId") batchId: String,
        @Query("qty") qty: Double,
        @Header("X-Tenant-ID") tenantId: String
    ): Response<Int>


    @DELETE("tmp-item-master/deleteByOrderIdAndItemIdAndBatchId/order/item/{itemId}/batch")
    suspend fun deleteByOrderIdAndItemIdAndBatchId(
        @Query("orderId") orderId: String,
        @Path("itemId") itemId: String,
        @Query("batchId") batchId: String,
        @Header("X-Tenant-ID") tenantId: String
    ): Response<Int>


    /**
     * UPI Type Management
     */

    @POST("upiType/create")
    suspend fun createUpiType(
        @Body upiType: TblUpiType,
        @Header("X-Tenant-ID") tenantId: String
    ): Response<TblUpiType>

    @GET("upiType/active")
    suspend fun getAllActiveUpiTypes(
        @Header("X-Tenant-ID") tenantId: String
    ): Response<List<TblUpiType>>

    @GET("upiType/getById/{id}")
    suspend fun getUpiTypeById(
        @Path("id") id: Long,
        @Header("X-Tenant-ID") tenantId: String
    ): Response<TblUpiType>

    @PUT("upiType/update/{id}")
    suspend fun updateUpiType(
        @Path("id") id: Long,
        @Body upiType: TblUpiType,
        @Header("X-Tenant-ID") tenantId: String
    ): Response<Int>

    @DELETE("upiType/delete/{id}")
    suspend fun deleteUpiType(
        @Path("id") id: Long,
        @Header("X-Tenant-ID") tenantId: String
    ): Response<Int>

    @GET("upiType/checkExistsByUpiTypeName")
    suspend fun checkUpiTypeExists(
        @Query("upi_type_name") name: String,
        @Header("X-Tenant-ID") tenantId: String
    ): Response<ApiResponse<Boolean>>

    @GET("menu/menuItem/getActiveSchemesByItem")
    suspend fun getActiveSchemesByItem(
        @Header("X-Tenant-ID") tenantId: String
    ): Response<List<InvItemMaster>>

    @GET("master/ledger/findBySupplier")
    suspend fun findBySupplier(
        @Header("X-Tenant-ID") tenantId: String
    ): Response<List<TblLedgerDetails>>

    @GET("master/ledger/findByCustomer")
    suspend fun findByCustomer(
        @Header("X-Tenant-ID") tenantId: String
    ): Response<List<TblLedgerDetails>>


    @GET("master/ledger/findAllLedgerWithScheme")
    suspend fun findAllLedgerWithScheme(
        @Header("X-Tenant-ID") tenantId: String
    ): Response<List<InvLedgerMaster>>

    @GET("master/ledger/updateOpeningBalance/{ledgerId}")
    suspend fun updateOpeningBalance(
        @Path("ledgerId") ledgerId: Long,
        @Query("openingBalance") openingBalance: Double,
        @Header("X-Tenant-ID") tenantId: String
    ): ApiResponse<Boolean>

    @PUT("inv-ledger-balance/updateLedgerBalance/{id}")
    suspend fun updateLedgerBalance(
        @Path("id") id: String,
        @Body request: TblInvLedgerBalance,
        @Header("X-Tenant-ID") tenantId: String
    ): Response<Int>

    @POST("inv-ledger-balance/createLedgerBalance")
    suspend fun createLedgerBalance(
        @Body request: TblInvLedgerBalance,
        @Header("X-Tenant-ID") tenantId: String
    ): Response<TblInvLedgerBalance>


    /**
     * Sales Management
     */

    @POST("sales-masters/add")
    suspend fun createSalesMaster(
        @Body request: SalesMasterRequest,
        @Header("X-Tenant-ID") tenantId: String
    ): Response<SalesMasterResponse>

    @GET("sales-masters/getAll")
    suspend fun getAllSalesMasters(@Header("X-Tenant-ID") tenantId: String): Response<List<SalesMasterResponse>>

    @POST("sales-details/add")
    suspend fun createSalesDetails(
        @Body request: SalesDetailsRequest,
        @Header("X-Tenant-ID") tenantId: String
    ): Response<SalesDetailsResponse>

    @GET("sales-details/getAll")
    suspend fun getAllSalesDetails(@Header("X-Tenant-ID") tenantId: String): Response<List<SalesDetailsResponse>>

    @DELETE("sales-details/delete/{id}")
    suspend fun deleteSalesDetails(
        @Path("id") id: Long,
        @Header("X-Tenant-ID") tenantId: String
    ): Response<Boolean>

    @PUT("sales-details/update/{id}")
    suspend fun updateSalesDetails(
        @Path("id") id: Long,
        @Body request: SalesDetailsRequest,
        @Header("X-Tenant-ID") tenantId: String
    ): Response<SalesDetailsResponse>

    @PUT("sales-masters/update")
    suspend fun updateSalesMaster(
        @Query("id") id: String,
        @Body request: SalesMasterRequest,
        @Header("X-Tenant-ID") tenantId: String
    ): Response<SalesMasterResponse>


    /**
     * Batch Management
     */

    @GET("batches/getBatchByItemId/{item_id}")
    suspend fun getAllBatches(
        @Path("item_id") itemId: String,
        @Header("X-Tenant-ID") tenantId: String
    ): Response<List<TblBatchResponse>>

    @GET("batches/updateStockQtyByBatchNumber")
    suspend fun updateStockQtyByBatchNumber(
        @Query("batchNumber") batchNumber: String,
        @Query("stockQty") stockQty: Double,
        @Header("X-Tenant-ID") tenantId: String
    ): Response<Int>



    @GET("batches/getBatchByBatchNumber/{batch_number}")
    suspend fun getBatchByBatchNumber(
        @Path("batch_number") batchNumber: String,
        @Header("X-Tenant-ID") tenantId: String
    ): Response<TblBatchResponse>


    /**
     * Scheme Management
     */

    @GET("schemes/checkExistByName")
    suspend fun checkSchemeExists(
        @Query("schemeName") schemeName: String,
        @Header("X-Tenant-ID") tenantId: String
    ): Response<ApiResponse<Boolean>>

    @GET("schemes/getByIsActive")
    suspend fun getAllSchemes(@Header("X-Tenant-ID") tenantId: String): Response<List<Scheme>>

    @GET("schemes/getById/{id}")
    suspend fun getSchemeById(
        @Path("id") id: Long,
        @Header("X-Tenant-ID") tenantId: String
    ): Response<Scheme>

    @POST("schemes/add")
    suspend fun addScheme(
        @Body scheme: Scheme,
        @Header("X-Tenant-ID") tenantId: String
    ): Response<Scheme>

    @PUT("schemes/update/{id}")
    suspend fun updateScheme(
        @Path("id") id: String,
        @Body scheme: Scheme,
        @Header("X-Tenant-ID") tenantId: String
    ): Response<Int>

    @DELETE("schemes/delete/{id}")
    suspend fun deleteScheme(
        @Path("id") id: String,
        @Header("X-Tenant-ID") tenantId: String
    ): Response<ResponseBody>


    /**
     * Scheme Details Management
     */

    @GET("scheme-details/checkExistBySchemeIdAndItemId")
    suspend fun checkSchemeDetailsExists(
        @Query("schemeId") schemeId: String,
        @Query("itemId") itemId: String,
        @Header("X-Tenant-ID") tenantId: String
    ): Response<ApiResponse<Boolean>>

    @GET("scheme-details/getAll")
    suspend fun getAllSchemeDetails(@Header("X-Tenant-ID") tenantId: String): List<SchemeDetailsResponse>

    @GET("scheme-details/getById/{id}")
    suspend fun getSchemeDetailsById(
        @Path("id") id: Long,
        @Header("X-Tenant-ID") tenantId: String
    ): Response<SchemeDetailsResponse>

    @POST("scheme-details/add")
    suspend fun addSchemeDetails(
        @Body schemeDetails: SchemeDetailsRequest,
        @Header("X-Tenant-ID") tenantId: String
    ): Response<SchemeDetailsResponse>

    @PUT("scheme-details/update/{id}")
    suspend fun updateSchemeDetails(
        @Path("id") id: Long,
        @Body schemeDetails: SchemeDetailsRequest,
        @Header("X-Tenant-ID") tenantId: String
    ): Boolean

    @DELETE("scheme-details/delete/{id}")
    suspend fun deleteSchemeDetails(
        @Path("id") id: Long,
        @Header("X-Tenant-ID") tenantId: String
    ): Boolean


    @GET("inventory-report/getSalesDetailsByMenuItemId")
    suspend fun getInvItemWiseReport(
        @Query("fromDate") fromDate: String,
        @Query("toDate") toDate: String,
        @Header("X-Tenant-ID") tenantId: String
    ) : Response<List<InvItemReport>>

    @GET("inventory-report/getSalesDetailsByDateRange")
    suspend fun getSalesDetailsByDateRange(
        @Query("fromDate") fromDate: String,
        @Query("toDate") toDate: String,
        @Header("X-Tenant-ID") tenantId: String
    ): Response<List<SalesDetailsReportResponse>>

    @GET("inventory-report/getPurchaseReport")
    suspend fun getPurchaseReport(
        @Query("fromDate") fromDate: String,
        @Query("toDate") toDate: String,
        @Header("X-Tenant-ID") tenantId: String
    ): Response<List<PurcahseReportResponse>>

    @GET("inventory-report/getPurchaseReturnReport")
    suspend fun getPurchaseReturnReport(
        @Query("fromDate") fromDate: String,
        @Query("toDate") toDate: String,
        @Header("X-Tenant-ID") tenantId: String
    ): Response<List<PurcahseReportResponse>>

    @GET("inventory-report/getSalesReturnReport")
    suspend fun getSalesReturnReport(
        @Query("fromDate") fromDate: String,
        @Query("toDate") toDate: String,
        @Header("X-Tenant-ID") tenantId: String
    ): Response<List<PurcahseReportResponse>>


    @GET("inventory-report/getSalesDetailsByCategory")
    suspend fun getInvCategoryWiseReport(
        @Query("fromDate") fromDate: String,
        @Query("toDate") toDate: String,
        @Header("X-Tenant-ID") tenantId: String
    ) : Response<List<InvCategoryReport>>

    @GET("inventory-report/getGSTReport")
    suspend fun getInvGSTReport(
        @Query("fromDate") fromDate: String,
        @Query("toDate") toDate: String,
        @Header("X-Tenant-ID") tenantId: String
    ) : Response<List<InvReportGSTResponse>>

    @GET("inventory-report/getGstB2CReport")
    suspend fun getInvGstB2CReport(
        @Query("fromDate") fromDate: String,
        @Query("toDate") toDate: String,
        @Header("X-Tenant-ID") tenantId: String
    ) : Response<List<InvReportGstB2CResponse>>

    @GET("inventory-report/getHsnReport")
    suspend fun getInvHsnReport(
        @Query("fromDate") fromDate: String,
        @Query("toDate") toDate: String,
        @Header("X-Tenant-ID") tenantId: String
    ) : Response<List<InvHsnReport>>

    @GET("inventory-report/getGstB2BReport")
    suspend fun getInvGstB2BReport(
        @Query("fromDate") fromDate: String,
        @Query("toDate") toDate: String,
        @Header("X-Tenant-ID") tenantId: String
    ) : Response<List<InvGstB2BResponse>>

    @GET("inventory-report/getDailyProfitReport")
    suspend fun getDailyProfitReport(
        @Query("fromDate") fromDate: String,
        @Query("toDate") toDate: String,
        @Header("X-Tenant-ID") tenantId: String
    ): Response<List<DailyProfitResponse>>

    @GET("inventory-report/getStaffSalesReport")
    suspend fun getStaffSalesReport(
        @Query("fromDate") fromDate: String,
        @Query("toDate") toDate: String,
        @Header("X-Tenant-ID") tenantId: String
    ): Response<List<InvStaffSalesReportResponse>>



    /**
     * Area Management
     */

    @GET("table/area/getAreasByIsActive")
    suspend fun getAllAreas(@Header("X-Tenant-ID") tenantId: String): Response<List<Area>>

    @POST("table/area/addArea")
    suspend fun createArea(
        @Body area: Area,
        @Header("X-Tenant-ID") tenantId: String
    ): Response<Area>

    @PUT("table/area/updateAreas/{area_id}")
    suspend fun updateArea(
        @Path("area_id") lng: Long,
        @Body area: Area,
        @Header("X-Tenant-ID") tenantId: String
    ): Response<Int>

    @DELETE("table/area/deleteAreaById/{area_id}")
    suspend fun deleteArea(
        @Path("area_id") lng: Long,
        @Header("X-Tenant-ID") tenantId: String
    ): Response<ResponseBody>

    /**
     * Table Management
     */

    @GET("table/table/getTablesByIsActive")
    suspend fun getAllTables(@Header("X-Tenant-ID") tenantId: String): Response<List<Table>>

    @GET("table/table/getTablesByActive")
    suspend fun getActiveTables(@Header("X-Tenant-ID") tenantId: String): Response<List<TableStatusResponse>>

    @GET("table/table/getTableByAreaId/{area_id}")
    suspend fun getTablesBySection(
        @Path("area_id") section: Long,
        @Header("X-Tenant-ID") tenantId: String
    ): Response<List<TableStatusResponse>>

    @GET("table/table/getTable/{table_id}")
    suspend fun getTablesByStatus(
        @Path("table_id") tableId: Long,
        @Header("X-Tenant-ID") tenantId: String
    ): Table

    @PUT("tables/{id}/status")
    suspend fun updateTableStatus(
        @Path("id") tableId: Long,
        @Query("status") status: String,
        @Header("X-Tenant-ID") tenantId: String
    ): Response<Void>

    @POST("table/table/addTable")
    suspend fun createTable(
        @Body table: TblTable,
        @Header("X-Tenant-ID") tenantId: String
    ): Response<Table>

    @PUT("table/table/updateTables/{table_id}")
    suspend fun updateTable(
        @Path("table_id") lng: Long,
        @Body table: TblTable,
        @Header("X-Tenant-ID") tenantId: String
    ): Response<Int>

    @DELETE("table/table/deleteTableById/{table_id}")
    suspend fun deleteTable(
        @Path("table_id") lng: Long,
        @Header("X-Tenant-ID") tenantId: String
    ): Response<Int>

    @GET("table/table/updateTableAvailabilityByTableId/{table_id}")
    suspend fun updateTableAvailability(
        @Path("table_id") tableId: Long,
        @Query("table_availability") status: String,
        @Header("X-Tenant-ID") tenantId: String
    ): Int

    @DELETE("table/table/deleteTableById/{table_id}")
    suspend fun deleteTable(
        @Path("table_id") id: Int,
        @Header("X-Tenant-ID") tenantId: String
    ): Response<ResponseBody>

    @GET("table/table/updateTableOpenStatusByTableId/{table_id}")
    suspend fun updateTableOpenStatus(
        @Path("table_id") tableId: Long,
        @Query("is_open") status: Boolean,
        @Header("X-Tenant-ID") tenantId: String
    ): Response<Int>

    @GET("table/table/resetAllTableOpenStatus")
    suspend fun resetAllTableOpenStatus(
        @Header("X-Tenant-ID") tenantId: String
    ): Response<Int>


    /**
     * Debtor Management
     */

    @GET("debtor/checkDebtorExists")
    suspend fun checkDebtorExists(
        @Query("ledgerId") ledgerId: String,
        @Query("areaId") areaId: String,
        @Query("schemeId") schemeId: String,
        @Header("X-Tenant-ID") tenantId: String
    ): Response<ApiResponse<Boolean>>

    @GET("debtor/getAllDebtors")
    suspend fun getAllDebtors(@Header("X-Tenant-ID") tenantId: String): List<DebtorResponse>

    @GET("debtor/getDebtorById/{id}")
    suspend fun getDebtorById(
        @Path("id") id: Long,
        @Header("X-Tenant-ID") tenantId: String
    ): Response<DebtorResponse>

    @POST("debtor/createDebtor")
    suspend fun createDebtor(
        @Body debtorRequest: DebtorRequest,
        @Header("X-Tenant-ID") tenantId: String
    ): DebtorResponse

    @PUT("debtor/updateDebtor/{id}")
    suspend fun updateDebtor(
        @Path("id") id: Long,
        @Body debtorRequest: DebtorRequest,
        @Header("X-Tenant-ID") tenantId: String
    ): Response<String>

    @DELETE("debtor/deleteDebtor/{id}")
    suspend fun deleteDebtor(
        @Path("id") id: Long,
        @Header("X-Tenant-ID") tenantId: String
    ): Response<String>

    /**
     * InvAreaGroup Management
     */

    @GET("master/invAreaGroup/checkExistingAreaGroupName")
    suspend fun checkInvAreaGroupExists(
        @Query("areaGroupName") areaGroupName: String,
        @Header("X-Tenant-ID") tenantId: String
    ): Response<ApiResponse<Boolean>>

    @GET("master/invAreaGroup/getAllInvAreaGroup")
    suspend fun getAllInvAreaGroup(@Header("X-Tenant-ID") tenantId: String): List<TblInvAreaGroup>

    @GET("master/invAreaGroup/getInvAreaGroupById/{id}")
    suspend fun getInvAreaGroupById(
        @Path("id") id: Long,
        @Header("X-Tenant-ID") tenantId: String
    ): Response<TblInvAreaGroup>

    @POST("master/invAreaGroup/createInvAreaGroup")
    suspend fun createInvAreaGroup(
        @Body tblInvAreaGroup: TblInvAreaGroup,
        @Header("X-Tenant-ID") tenantId: String
    ): TblInvAreaGroup

    @PUT("master/invAreaGroup/updateInvAreaGroup/{id}")
    suspend fun updateInvAreaGroup(
        @Path("id") id: String,
        @Body tblInvAreaGroup: TblInvAreaGroup,
        @Header("X-Tenant-ID") tenantId: String
    ): Response<Int>

    @DELETE("master/invAreaGroup/deleteInvAreaGroup/{id}")
    suspend fun deleteInvAreaGroup(
        @Path("id") id: String,
        @Header("X-Tenant-ID") tenantId: String
    ):Response<ResponseBody>

    /**
     * InvArea Management
     */

    @GET("master/invArea/checkExistingAreaName")
    suspend fun checkInvAreaExists(
        @Query("areaName") areaName: String,
        @Query("areaGroupId") areaGroupId: String,
        @Header("X-Tenant-ID") tenantId: String
    ): Response<ApiResponse<Boolean>>

    @GET("master/invArea/getAllInvArea")
    suspend fun getAllInvArea(@Header("X-Tenant-ID") tenantId: String): List<TblInvAreaResponse>

    @GET("master/invArea/getInvAreaById/{id}")
    suspend fun getInvAreaById(
        @Path("id") id: Long,
        @Header("X-Tenant-ID") tenantId: String
    ): Response<TblInvAreaResponse>

    @POST("master/invArea/createInvArea")
    suspend fun createInvArea(
        @Body tblInvAreaRequest: TblInvAreaRequest,
        @Header("X-Tenant-ID") tenantId: String
    ): TblInvAreaResponse

    @PUT("master/invArea/updateInvArea/{id}")
    suspend fun updateInvArea(
        @Path("id") id: String,
        @Body tblInvAreaRequest: TblInvAreaRequest,
        @Header("X-Tenant-ID") tenantId: String
    ): Response<String>

    @DELETE("master/invArea/deleteInvArea/{id}")
    suspend fun deleteInvArea(
        @Path("id") id: String,
        @Header("X-Tenant-ID") tenantId: String
    ): Response<ResponseBody>

    /**
     * InvTransactionDetails Management
     */

    @POST("inv-transaction-details/add")
    suspend fun addInvTransactionDetails(
        @Body request: InvTransactionDetailsRequest,
        @Header("X-Tenant-ID") tenantId: String
    ): Response<InvTransactionDetailsResponse>

    @POST("inv-transaction-details/addAll")
    suspend fun addAllInvTransactionDetailsRaw(
        @Body request: List<InvTransactionDetailsRequest>,
        @Header("X-Tenant-ID") tenantId: String
    ): Response<List<InvTransactionDetailsResponse>>

    /**
     * Saves the existing transaction detail rows and, from the same payload,
     * saves configured customer, employee, and GST detail rows.
     */
    suspend fun addAllInvTransactionDetails(
        request: List<InvTransactionDetailsRequest>,
        tenantId: String
    ): Response<List<InvTransactionDetailsResponse>> {
        val response = addAllInvTransactionDetailsRaw(request, tenantId)
        if (response.isSuccessful) {
            val transactionId = request.firstOrNull()?.transactionId
            val settings = if (transactionId.isNullOrBlank()) {
                emptyList()
            } else {
                getInvTransactionSettingsByTransactionId(transactionId, tenantId)
            }
            persistConfiguredTransactionDetails(this, tenantId, settings, request)
        }
        return response
    }

    @GET("inv-transaction-details/getAll")
    suspend fun getAllInvTransactionDetails(
        @Header("X-Tenant-ID") tenantId: String
    ): Response<List<InvTransactionDetailsResponse>>

    @GET("inv-transaction-details/getByTransactionIdAndMemberId")
    suspend fun getTranasctionDetailsByTransactionIdAndMemberId(
        @Query("transactionId") transactionId: String,
        @Query("memberId") memberId: String,
        @Header("X-Tenant-ID") tenantId: String
    ): Response<List<InvTransactionDetailsResponse>>


    /**
     * Vehicle Management
     */

    @GET("vehicle/getVehicleByIsActive")
    suspend fun getVehicleByIsActive(
        @Header("X-Tenant-ID") tenantId: String
    ): Response<List<Vehicle>>

    /**
     * Vehicle transaction details
     */
    @POST("vehicle-details/add")
    suspend fun createVehicleDetails(
        @Body request: VehicleDetailsRequest,
        @Header("X-Tenant-ID") tenantId: String
    ): Response<VehicleDetailsResponse>

    @GET("vehicle-details/getAll")
    suspend fun getAllVehicleDetails(
        @Header("X-Tenant-ID") tenantId: String
    ): Response<List<VehicleDetailsResponse>>

    @GET("vehicle-details/getById/{id}")
    suspend fun getVehicleDetailsById(
        @Path("id") id: Long,
        @Header("X-Tenant-ID") tenantId: String
    ): Response<VehicleDetailsResponse>

    @PUT("vehicle-details/update/{id}")
    suspend fun updateVehicleDetails(
        @Path("id") id: Long,
        @Body request: VehicleDetailsRequest,
        @Header("X-Tenant-ID") tenantId: String
    ): Response<Int>

    @POST("vehicle-details/updateByBillNo")
    suspend fun updateVehicleDetailsByBillNo(
        @Body request: VehicleDetailsRequest,
        @Header("X-Tenant-ID") tenantId: String
    ): Response<Int>

    @DELETE("vehicle-details/delete/{id}")
    suspend fun deleteVehicleDetails(
        @Path("id") id: Long,
        @Header("X-Tenant-ID") tenantId: String
    ): Response<Int>

    /**
     * Vehicle settings management
     * These endpoints map to the separately supplied /api/vehicles controller.
     */
     @GET("vehicles/checkexists")
     suspend fun checkVehicleExists(
         @Query("vehicle_name") vehicleName: String,
         @Query("vehicle_group_id") vehicleGroupId: String,
         @Header("X-Tenant-ID") tenantId: String
     ): Response<ApiResponse<Boolean>>

     @GET("vehicles/getAll")
     suspend fun getVehicleSettings(
         @Header("X-Tenant-ID") tenantId: String
     ): Response<List<VehicleSettingsResponse>>

     @GET("vehicles/getById/{id}")
     suspend fun getVehicleSettingById(
         @Path("id") id: String,
         @Header("X-Tenant-ID") tenantId: String
     ): Response<VehicleSettingsResponse>

     @POST("vehicles/add")
     suspend fun createVehicleSetting(
         @Body request: VehicleSettingsRequest,
         @Header("X-Tenant-ID") tenantId: String
     ): Response<VehicleSettingsResponse>

     @PUT("vehicles/update/{id}")
     suspend fun updateVehicleSetting(
         @Path("id") id: String,
         @Body request: VehicleSettingsRequest,
         @Header("X-Tenant-ID") tenantId: String
     ): Response<Int>

     @DELETE("vehicles/delete/{id}")
     suspend fun deleteVehicleSetting(
         @Path("id") id: String,
         @Header("X-Tenant-ID") tenantId: String
     ): Response<Int>

     /**
      * Vehicle group settings management
      */
     @GET("vehicle-groups/checkexists")
     suspend fun checkVehicleGroupExists(
         @Query("group_name") groupName: String,
         @Header("X-Tenant-ID") tenantId: String
     ): Response<ApiResponse<Boolean>>

     @GET("vehicle-groups/getAll")
     suspend fun getVehicleSettingGroups(
         @Header("X-Tenant-ID") tenantId: String
     ): Response<List<VehicleSettingsGroup>>

     @GET("vehicle-groups/getById/{id}")
     suspend fun getVehicleSettingGroupById(
         @Path("id") id: String,
         @Header("X-Tenant-ID") tenantId: String
     ): Response<VehicleSettingsGroup>

     @POST("vehicle-groups/add")
     suspend fun createVehicleSettingGroup(
         @Body request: VehicleSettingsGroupRequest,
         @Header("X-Tenant-ID") tenantId: String
     ): Response<VehicleSettingsGroup>

     @PUT("vehicle-groups/update/{id}")
     suspend fun updateVehicleSettingGroup(
         @Path("id") id: String,
         @Body request: VehicleSettingsGroupRequest,
         @Header("X-Tenant-ID") tenantId: String
     ): Response<Int>

     @DELETE("vehicle-groups/delete/{id}")
     suspend fun deleteVehicleSettingGroup(
         @Path("id") id: String,
         @Header("X-Tenant-ID") tenantId: String
     ): Response<Int>


    /**
     * Purchase Management
     */

    @POST("purchases/createPurchaseByCounterId")
    suspend fun createPurchaseMaster(
        @Body request: PurchaseMasterRequest,
        @Header("X-Tenant-ID") tenantId: String
    ): Response<PurchaseMasterResponse>

    @POST("purchases/saveWithDetails")
    suspend fun saveWithDetails(
        @Body request: PurchaseWithDetailsRequest,
        @Header("X-Tenant-ID") tenantId: String
    ): Response<PurchaseMasterResponse>

    @GET("purchases/findAll")
    suspend fun getAllPurchaseMasters(
        @Header("X-Tenant-ID") tenantId: String
    ): Response<List<PurchaseMasterResponse>>

    @POST("purchaseDetails/createPurchaseDetails")
    suspend fun createPurchaseDetails(
        @Body request: PurchaseDetailsRequest,
        @Header("X-Tenant-ID") tenantId: String
    ): Response<PurchaseDetailsResponse>

    @GET("purchaseDetails/findAll")
    suspend fun getAllPurchaseDetails(
        @Header("X-Tenant-ID") tenantId: String
    ): Response<List<PurchaseDetailsResponse>>

    @DELETE("purchaseDetails/deletePurchaseDetailsById/{id}")
    suspend fun deletePurchaseDetails(
        @Path("id") id: Long,
        @Header("X-Tenant-ID") tenantId: String
    ): Response<Boolean>


    /**
     * Stock Plus (Purchase stock increase)
     */

    @PUT("itemMaster/updateStockPlus/{id}/{qty}")
    suspend fun updateStockPlus(
        @Path("id") id: String,
        @Path("qty") qty: Double,
        @Header("X-Tenant-ID") tenantId: String
    ): Response<Int>


    /**
     * Batch Create/Update for Purchase
     */

    @POST("batches/addBatch")
    suspend fun createBatch(
        @Body request: TblBatchRequest,
        @Header("X-Tenant-ID") tenantId: String
    ): Response<TblBatchResponse>

    @PUT("batches/update/{batch_id}")
    suspend fun updateBatch(
        @Path("batch_id") batchId: Long,
        @Body request: TblBatchRequest,
        @Header("X-Tenant-ID") tenantId: String
    ): Response<TblBatchResponse>


    /**
     * Purchase Return Management
     */

    @POST("purchasesReturn/add")
    suspend fun createPurchaseReturnMaster(
        @Body request: TblPurchaseReturnMasterRequest,
        @Header("X-Tenant-ID") tenantId: String
    ): Response<TblPurchaseReturnMasterResponse>

    @GET("purchasesReturn/findAll")
    suspend fun getAllPurchaseReturnMasters(
        @Header("X-Tenant-ID") tenantId: String
    ): Response<List<TblPurchaseReturnMasterResponse>>

    @POST("purchaseReturnDetails/add")
    suspend fun createPurchaseReturnDetails(
        @Body request: TblPurchaseReturnDetailsRequest,
        @Header("X-Tenant-ID") tenantId: String
    ): Response<TblPurchaseReturnDetailsResponse>

    @GET("purchaseReturnDetails/getAll")
    suspend fun getAllPurchaseReturnDetails(
        @Header("X-Tenant-ID") tenantId: String
    ): Response<List<TblPurchaseReturnDetailsResponse>>

    @DELETE("purchaseReturnDetails/deletePurchaseReturnDetailsById/{id}")
    suspend fun deletePurchaseReturnDetails(
        @Path("id") id: Long,
        @Header("X-Tenant-ID") tenantId: String
    ): Response<Boolean>

    @GET("purchases/findByLedgerId/{ledgerId}")
    suspend fun getPurchaseMastersByLedgerId(
        @Path("ledger_id") ledgerId: String,
        @Header("X-Tenant-ID") tenantId: String
    ): Response<List<PurchaseMasterResponse>>

    @GET("purchaseDetails/findByPurchaseMasterId")
    suspend fun getPurchaseDetailsByMasterId(
        @Query("purchaseMasterId") masterId: String,
        @Header("X-Tenant-ID") tenantId: String
    ): Response<List<PurchaseDetailsResponse>>

    @PUT("purchases/updatePurchase")
    suspend fun updatePurchaseMaster(
        @Query("id") id: String,
        @Body request: PurchaseMasterRequest,
        @Header("X-Tenant-ID") tenantId: String
    ): Response<Int>

    @PUT("purchaseDetails/updatePurchaseDetails/{id}")
    suspend fun updatePurchaseDetails(
        @Path("id") id: Long,
        @Body request: PurchaseDetailsRequest,
        @Header("X-Tenant-ID") tenantId: String
    ): Response<Int>

    @GET("purchase-return-details/getByMasterId")
    suspend fun getPurchaseReturnDetailsByMasterId(
        @Query("master_id") masterId: String,
        @Header("X-Tenant-ID") tenantId: String
    ): Response<List<TblPurchaseReturnDetailsResponse>>

    @PUT("purchase-return-masters/update/{id}")
    suspend fun updatePurchaseReturnMaster(
        @Path("id") id: String,
        @Body request: TblPurchaseReturnMasterRequest,
        @Header("X-Tenant-ID") tenantId: String
    ): Response<TblPurchaseReturnMasterResponse>

    @PUT("purchase-return-details/update/{id}")
    suspend fun updatePurchaseReturnDetails(
        @Path("id") id: Long,
        @Body request: TblPurchaseReturnDetailsRequest,
        @Header("X-Tenant-ID") tenantId: String
    ): Response<TblPurchaseReturnDetailsResponse>

    /**
     * Sales Return Management
     */

    @GET("sales-return-masters/getAll")
    suspend fun getAllSalesReturnMasters(@Header("X-Tenant-ID") tenantId: String): Response<List<SalesReturnMasterResponse>>

    @GET("sales-return-details/getOrderDetailsBySalesReturnMasterId")
    suspend fun getSalesReturnDetailsByMasterId(
        @Query("salesMasterId") masterId: String,
        @Header("X-Tenant-ID") tenantId: String
    ): Response<List<SalesReturnDetailsResponse>>

    @DELETE("sales-return-details/deleteSalesReturnDetailsById/{id}")
    suspend fun deleteSalesReturnDetails(
        @Path("id") id: Long,
        @Header("X-Tenant-ID") tenantId: String
    ): Response<Boolean>

    @PUT("sales-return-masters/update/{id}")
    suspend fun updateSalesReturnMaster(
        @Path("id") id: String,
        @Body request: SalesReturnMasterRequest,
        @Header("X-Tenant-ID") tenantId: String
    ): Response<SalesReturnMasterResponse>

    @PUT("sales-return-details/update/{id}")
    suspend fun updateSalesReturnDetails(
        @Path("id") id: Long,
        @Body request: SalesReturnDetailsRequest,
        @Header("X-Tenant-ID") tenantId: String
    ): Response<SalesReturnDetailsResponse>

    @POST("sales-return-masters/add")
    suspend fun createSalesReturnMaster(
        @Body request: SalesReturnMasterRequest,
        @Header("X-Tenant-ID") tenantId: String
    ): Response<SalesReturnMasterResponse>

    @POST("sales-return-details/add")
    suspend fun createSalesReturnDetails(
        @Body request: SalesReturnDetailsRequest,
        @Header("X-Tenant-ID") tenantId: String
    ): Response<SalesReturnDetailsResponse>

    @GET("sales-masters/findByLedgerId/{ledger_id}")
    suspend fun getSalesMastersByLedgerId(
        @Path("ledger_id") ledgerId: String,
        @Header("X-Tenant-ID") tenantId: String
    ): Response<List<SalesMasterResponse>>

    @GET("sales-details/getOrderDetailsBySalesMasterId")
    suspend fun getSalesDetailsByMasterId(
        @Query("salesMasterId") masterId: String,
        @Header("X-Tenant-ID") tenantId: String
    ): Response<List<SalesDetailsResponse>>

    /**
     * Product Management
     */

    @GET("products/product-master/getProductReport")
    suspend fun getProductReport(
        @Header("X-Tenant-ID") tenantId: String
    ): Response<List<ProductReportResponse>>

    @GET("products/product-master/getProductReportByDate")
    suspend fun getProductReportByDate(
        @Query("fromDate") fromDate: String,
        @Query("toDate") toDate: String,
        @Header("X-Tenant-ID") tenantId: String
    ): Response<List<ProductReportResponseWithDate>>

    @GET("products/product-master/getProductReportByDateRangeSales")
    suspend fun getProductReportByDateRangeSales(
        @Query("fromDate") fromDate: String,
        @Query("toDate") toDate: String,
        @Header("X-Tenant-ID") tenantId: String
    ): Response<List<ProductReportResponseWithDate>>

    @GET("products/product-master/getInvProductMasterByProductNo/{productNo}")
    suspend fun getInvProductMasterByProductNo(
        @Path("productNo") productNo: String,
        @Header("X-Tenant-ID") tenantId: String
    ): Response<List<InvProductDetailsResponse>>

    @GET("products/product-master/getAllInvProductMasters")
    suspend fun getAllInvProductMasters(
        @Header("X-Tenant-ID") tenantId: String
    ): Response<List<InvProductMasterResponse>>

    /**
     * Voucher Details
     */

    @GET("voucherDetails/findAll")
    suspend fun getAllVoucherDetails(
        @Header("X-Tenant-ID") tenantId: String
    ): Response<List<TblVoucherDetailsResponse>>

    @GET("voucherDetails/findById/{id}")
    suspend fun getVoucherDetailsById(
        @Path("id") id: Long,
        @Header("X-Tenant-ID") tenantId: String
    ): Response<TblVoucherDetailsResponse>

    @GET("voucherDetails/findByVoucherPrimary/{voucherPrimary}")
    suspend fun getVoucherDetailsByPrimary(
        @Path("voucherPrimary") voucherPrimary: Long,
        @Header("X-Tenant-ID") tenantId: String
    ): Response<List<TblVoucherDetailsResponse>>

    @POST("voucherDetails/create")
    suspend fun createVoucherDetails(
        @Body request: TblVoucherDetailsRequest,
        @Header("X-Tenant-ID") tenantId: String
    ): Response<TblVoucherDetailsResponse>

    @PUT("voucherDetails/update/{id}")
    suspend fun updateVoucherDetails(
        @Path("id") id: Long,
        @Body request: TblVoucherDetailsRequest,
        @Header("X-Tenant-ID") tenantId: String
    ): Response<Int>

    @DELETE("voucherDetails/delete/{id}")
    suspend fun deleteVoucherDetails(
        @Path("id") id: Long,
        @Header("X-Tenant-ID") tenantId: String
    ): Response<Int>

    /**
     * Physical Stock Management
     */

    @GET("inv-physical-stock/getAll")
    suspend fun getAllInvPhysicalStocks(
        @Header("X-Tenant-ID") tenantId: String
    ): Response<List<InvPhysicalStockResponse>>

    @GET("inv-physical-stock/getById/{id}")
    suspend fun getInvPhysicalStockById(
        @Path("id") id: Long,
        @Header("X-Tenant-ID") tenantId: String
    ): Response<InvPhysicalStockResponse>

    @POST("inv-physical-stock/add")
    suspend fun addInvPhysicalStock(
        @Body request: InvPhysicalStockRequest,
        @Header("X-Tenant-ID") tenantId: String
    ): Response<InvPhysicalStockResponse>

    @PUT("inv-physical-stock/update/{id}")
    suspend fun updateInvPhysicalStock(
        @Path("id") id: Long,
        @Body request: InvPhysicalStockRequest,
        @Header("X-Tenant-ID") tenantId: String
    ): Response<InvPhysicalStockResponse>

    @PUT("inv-physical-stock/bulkUpdateInvPhysicalStocks")
    suspend fun bulkUpdateInvPhysicalStocks(
        @Body requests: List<InvPhysicalStockRequest>,
        @Header("X-Tenant-ID") tenantId: String
    ): Response<List<InvPhysicalStockResponse>>

    @DELETE("inv-physical-stock/delete/{id}")
    suspend fun deleteInvPhysicalStock(
        @Path("id") id: Long,
        @Header("X-Tenant-ID") tenantId: String
    ): Response<Void>

    @GET("inv-physical-stock/checkExistsByBill/{bill}")
    suspend fun checkPhysicalStockExistsByBill(
        @Path("bill") bill: String,
        @Header("X-Tenant-ID") tenantId: String
    ): ApiResponse<Boolean>

    /**
     * Physical Stock Product Management
     */

    @GET("inv-physical-stock-product/getAll")
    suspend fun getAllInvPhysicalStockProducts(
        @Header("X-Tenant-ID") tenantId: String
    ): Response<List<InvPhysicalStockProductResponse>>

    @GET("inv-physical-stock-product/getById/{id}")
    suspend fun getInvPhysicalStockProductById(
        @Path("id") id: Long,
        @Header("X-Tenant-ID") tenantId: String
    ): Response<InvPhysicalStockProductResponse>

    @POST("inv-physical-stock-product/add")
    suspend fun addInvPhysicalStockProduct(
        @Body request: InvPhysicalStockProductRequest,
        @Header("X-Tenant-ID") tenantId: String
    ): Response<InvPhysicalStockProductResponse>

    @PUT("inv-physical-stock-product/update/{id}")
    suspend fun updateInvPhysicalStockProduct(
        @Path("id") id: Long,
        @Body request: InvPhysicalStockProductRequest,
        @Header("X-Tenant-ID") tenantId: String
    ): Response<InvPhysicalStockProductResponse>

    @PUT("inv-physical-stock-product/bulkUpdateInvPhysicalStockProducts")
    suspend fun bulkUpdateInvPhysicalStockProducts(
        @Body requests: List<InvPhysicalStockProductRequest>,
        @Header("X-Tenant-ID") tenantId: String
    ): Response<List<InvPhysicalStockProductResponse>>

    @DELETE("inv-physical-stock-product/delete/{id}")
    suspend fun deleteInvPhysicalStockProduct(
        @Path("id") id: Long,
        @Header("X-Tenant-ID") tenantId: String
    ): Response<Void>

    @GET("inv-physical-stock-product/checkExistsByBillNo/{billNo}")
    suspend fun checkPhysicalStockProductExistsByBillNo(
        @Path("billNo") billNo: String,
        @Header("X-Tenant-ID") tenantId: String
    ): ApiResponse<Boolean>

    /**
     * Product Master & Details (for items with show_product = true)
     */

    @POST("products/product-master/createInvProductMaster")
    suspend fun createInvProductMaster(
        @Body request: InvProductMasterRequest,
        @Header("X-Tenant-ID") tenantId: String
    ): Response<InvProductMasterResponse>

    @POST("products/product-master/createBulkInvProductMasters")
    suspend fun createBulkInvProductMasters(
        @Body requests: List<InvProductMasterRequest>,
        @Header("X-Tenant-ID") tenantId: String
    ): Response<List<InvProductMasterResponse>>

    @POST("products/product-master/bulkUpdateInvProductMasters")
    suspend fun bulkUpdateInvProductMasters(
        @Body requests: List<InvProductMasterRequest>,
        @Header("X-Tenant-ID") tenantId: String
    ): Response<List<InvProductMasterResponse>>

    @PUT("products/product-master/updateInvProductMaster/{id}")
    suspend fun updateInvProductMaster(
        @Path("id") id: Long,
        @Body request: InvProductMasterRequest,
        @Header("X-Tenant-ID") tenantId: String
    ): Response<String>

    @POST("products/product-details/createInvProductDetails")
    suspend fun createInvProductDetails(
        @Body request: InvProductDetailsRequest,
        @Header("X-Tenant-ID") tenantId: String
    ): Response<InvProductDetailsResponse>

    @POST("products/product-details/createBulkInvProductDetails")
    suspend fun createBulkInvProductDetails(
        @Body requests: List<InvProductDetailsRequest>,
        @Header("X-Tenant-ID") tenantId: String
    ): Response<List<InvProductDetailsResponse>>

    @POST("products/product-details/bulkUpdateInvProductDetails")
    suspend fun bulkUpdateInvProductDetails(
        @Body requests: List<InvProductDetailsRequest>,
        @Header("X-Tenant-ID") tenantId: String
    ): Response<List<InvProductDetailsResponse>>

    @GET("products/product-details/getInvProductDetailsByMemberId")
    suspend fun getInvProductDetailsByMemberId(
        @Query("memberId") memberId: String,
        @Header("X-Tenant-ID") tenantId: String
    ): Response<List<InvProductDetailsResponse>>

    @DELETE("products/product-details/updateInvProductDetailsByActive/{id}")
    suspend fun updateInvProductDetailsByActive(
        @Path("id") id: Long,
        @Query("productMasterId") productMasterId: String,
        @Header("X-Tenant-ID") tenantId: String
    ): Response<Boolean>


    @POST("products/tmp-products/createInvTmpProduct")
    suspend fun createTmpProduct(
        @Body request: TmpProductRequest,
        @Header("X-Tenant-ID") tenantId: String
    ): Response<Unit>

    @DELETE("products/tmp-products/deleteByPurchaseMasterId")
    suspend fun deleteTmpProductsByPurchaseMasterId(
        @Query("purchaseMasterId") purchaseMasterId: String,
        @Header("X-Tenant-ID") tenantId: String
    ): Response<Unit>

    /**
     * Godown
     */

    @GET("godowns/getAll")
    suspend fun getAllGodowns(
        @Header("X-Tenant-ID") tenantId: String
    ): Response<List<TblGodown>>

    @GET("godowns/getById/{id}")
    suspend fun getGodownById(
        @Path("id") id: String,
        @Header("X-Tenant-ID") tenantId: String
    ): Response<TblGodown>

    @POST("godowns/add")
    suspend fun addGodown(
        @Body godown: TblGodown,
        @Header("X-Tenant-ID") tenantId: String
    ): Response<TblGodown>

    @PUT("godowns/update/{id}")
    suspend fun updateGodown(
        @Path("id") id: String,
        @Body godown: TblGodown,
        @Header("X-Tenant-ID") tenantId: String
    ): Response<TblGodown>

    @DELETE("godowns/delete/{id}")
    suspend fun deleteGodown(
        @Path("id") id: String,
        @Header("X-Tenant-ID") tenantId: String
    ): Response<Unit>

    @GET("godowns/maxOrderBy")
    suspend fun getMaxOrderByGodown(
        @Header("X-Tenant-ID") tenantId: String
    ): Response<Map<String, Long>>

    @GET("godowns/checkExistsByName")
    suspend fun checkExistsOrNotGodown(
        @Query("goDownName") goDownName: String,
        @Header("X-Tenant-ID") tenantId: String
    ): Response<ApiResponse<Boolean>>

    @GET("customer/getNextCustomerCode")
    suspend fun getNextCustomerCode(@Header("X-Tenant-ID") tenantId: String): Response<Map<String, String>>

    @GET("emp-ids/getNextEmpCode")
    suspend fun getNextEmpCode(@Header("X-Tenant-ID") tenantId: String): Response<Map<String, String>>

    @GET("settings/counter/getNextCounterCode")
    suspend fun getNextCounterCode(@Header("X-Tenant-ID") tenantId: String): Response<Map<String, String>>

    @GET("godowns/getNextGodownCode")
    suspend fun getNextGodownCode(@Header("X-Tenant-ID") tenantId: String): Response<Map<String, String>>

    @GET("master/invArea/getNextAreaCode")
    suspend fun getNextAreaCode(@Header("X-Tenant-ID") tenantId: String): Response<Map<String, String>>

    @GET("master/invAreaGroup/getNextAreaGroupCode")
    suspend fun getNextAreaGroupCode(@Header("X-Tenant-ID") tenantId: String): Response<Map<String, String>>

    @GET("menu/itemCategoryGroup/getNextCategoryGroupCode")
    suspend fun getNextCategoryGroupCode(@Header("X-Tenant-ID") tenantId: String): Response<Map<String, String>>

    @GET("inv-transactions/getNextTransactionCode")
    suspend fun getNextTransactionCode(@Header("X-Tenant-ID") tenantId: String): Response<Map<String, String>>

    @GET("menu/itemCategory/getNextCategoryCode")
    suspend fun getNextCategoryCode(@Header("X-Tenant-ID") tenantId: String): Response<Map<String, String>>

    @GET("master/ledger/getNextLedgerCode")
    suspend fun getNextLedgerCode(@Header("X-Tenant-ID") tenantId: String): Response<Map<String, String>>

    @GET("menu/getNextMenuCode")
    suspend fun getNextMenuCode(@Header("X-Tenant-ID") tenantId: String): Response<Map<String, String>>

    @GET("menu/menuItem/getNextMenuItemCode")
    suspend fun getNextMenuItemCode(@Header("X-Tenant-ID") tenantId: String): Response<Map<String, String>>

    @GET("role/getNextRoleCode")
    suspend fun getNextRoleCode(@Header("X-Tenant-ID") tenantId: String): Response<Map<String, String>>

    @GET("schemes/getNextSchemeCode")
    suspend fun getNextSchemeCode(@Header("X-Tenant-ID") tenantId: String): Response<Map<String, String>>

    @GET("auth/getNextStaffCode")
    suspend fun getNextStaffCode(@Header("X-Tenant-ID") tenantId: String): Response<Map<String, String>>

    @GET("settings/tax/getNextTaxCode")
    suspend fun getNextTaxCode(@Header("X-Tenant-ID") tenantId: String): Response<Map<String, String>>

    @GET("settings/unit/getNextUnitCode")
    suspend fun getNextUnitCode(@Header("X-Tenant-ID") tenantId: String): Response<Map<String, String>>

    @GET("vehicles/getNextVehicleCode")
    suspend fun getNextVehicleCode(@Header("X-Tenant-ID") tenantId: String): Response<Map<String, String>>

    @GET("vehicle-groups/getNextVehicleGroupCode")
    suspend fun getNextVehicleGroupCode(@Header("X-Tenant-ID") tenantId: String): Response<Map<String, String>>

    @GET("settings/voucher/getNextVoucherCode")
    suspend fun getNextVoucherCode(@Header("X-Tenant-ID") tenantId: String): Response<Map<String, String>>

    @GET("settings/voucher/voucherType/getNextVoucherTypeCode")
    suspend fun getNextVoucherTypeCode(@Header("X-Tenant-ID") tenantId: String): Response<Map<String, String>>

    @GET("master/group/getNextGroupCode")
    suspend fun getNextGroupCode(@Header("X-Tenant-ID") tenantId: String): Response<Map<String, String>>

}