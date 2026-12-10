package com.example.data

object DefaultCategories {
    fun all(): List<CategoryEntity> = listOf(
        // 12 Default Expense Categories
        CategoryEntity("cat_food", "Food", CategoryType.EXPENSE.name, "restaurant", 0xFFEA580C, "Groceries,Dining Out,Coffee,Delivery", true),
        CategoryEntity("cat_shopping", "Shopping", CategoryType.EXPENSE.name, "shopping_bag", 0xFFDB2777, "Clothing,Electronics,Home Goods", true),
        CategoryEntity("cat_transport", "Transportation", CategoryType.EXPENSE.name, "directions_car", 0xFF2563EB, "Fuel,Metro & Cab,Parking,Maintenance", true),
        CategoryEntity("cat_housing", "Housing", CategoryType.EXPENSE.name, "home", 0xFF0D9488, "Rent,Maintenance,Repairs", true),
        CategoryEntity("cat_health", "Healthcare", CategoryType.EXPENSE.name, "medical_services", 0xFFDC2626, "Pharmacy,Doctor Visit,Diagnostics", true),
        CategoryEntity("cat_education", "Education", CategoryType.EXPENSE.name, "school", 0xFF0E7490, "Courses,Books,Certifications", true),
        CategoryEntity("cat_entertainment", "Entertainment", CategoryType.EXPENSE.name, "movie", 0xFFD97706, "Streaming,Movies,Events,Gaming", true),
        CategoryEntity("cat_utilities", "Utilities", CategoryType.EXPENSE.name, "bolt", 0xFF0284C7, "Electricity,Internet,Mobile,Gas", true),
        CategoryEntity("cat_travel", "Travel", CategoryType.EXPENSE.name, "flight", 0xFF1D5B8C, "Flights,Hotels,Trains,Trips", true),
        CategoryEntity("cat_insurance", "Insurance", CategoryType.EXPENSE.name, "shield", 0xFF059669, "Health Insurance,Term Life,Vehicle", true),
        CategoryEntity("cat_personal", "Personal Care", CategoryType.EXPENSE.name, "spa", 0xFF0F766E, "Fitness,Salon,Wellness", true),
        CategoryEntity("cat_other_exp", "Other", CategoryType.EXPENSE.name, "more_horiz", 0xFF64748B, "Gifts,Donations,Misc", true),

        // 7 Default Income Categories
        CategoryEntity("cat_salary", "Salary", CategoryType.INCOME.name, "payments", 0xFF057A55, "Monthly Pay,Bonus,Reimbursements", true),
        CategoryEntity("cat_business", "Business", CategoryType.INCOME.name, "storefront", 0xFF0D9488, "Sales,Consulting,Retainers", true),
        CategoryEntity("cat_freelance", "Freelance", CategoryType.INCOME.name, "laptop_mac", 0xFF2563EB, "Design,Engineering,Advisory", true),
        CategoryEntity("cat_inv_inc", "Investments", CategoryType.INCOME.name, "trending_up", 0xFF16A34A, "Dividends,Capital Gains", true),
        CategoryEntity("cat_rental", "Rental Income", CategoryType.INCOME.name, "apartment", 0xFFB45309, "Residential,Commercial", true),
        CategoryEntity("cat_interest", "Interest", CategoryType.INCOME.name, "account_balance", 0xFF0284C7, "Savings Interest,FD Maturity", true),
        CategoryEntity("cat_other_inc", "Other Income", CategoryType.INCOME.name, "redeem", 0xFF64748B, "Cashback,Refunds,Gifts", true)
    )
}
