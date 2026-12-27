package com.expensetracker.data;

/** How categories group into families, and which ones are money merely passing through. */
public final class CategoryFamilies {

    /** Neither earned nor spent, so totals leave these out. SQL list of names. */
    public static final String NEUTRAL = "('Money held for others','Seller share','Own transfer','Cash withdrawal','Borrowed money','Loan paid back','Lent money','Debt payment','Savings and equb','Savings withdrawal','Equb payout')";
    public static final String COUNTED = " AND categoryId NOT IN "
            + "(SELECT id FROM categories WHERE name IN " + NEUTRAL + ") ";

    /** Family, icon key, comma-separated category names. */
    public static final String[][] EXPENSE = {
            {"Food", "food", "Food,Groceries,Eating out,Coffee and tea"},
            {"Home", "rent", "Rent,Utilities,Water,Cooking fuel,Home repairs,Household items"},
            {"Transport", "transport", "Transport,Taxi and bajaj,Fuel and car,Vehicle repairs"},
            {"Phone and internet", "phone", "Mobile and data,Internet"},
            {"Health", "health", "Health,Medicine,Insurance"},
            {"School", "education", "Education,School supplies,Dorm and printing,Cost-sharing repayment"},
            {"Personal", "shopping", "Shopping,Clothes,Hair and beauty,Fitness"},
            {"Family and community", "gift", "Family support,Children,Iddir,Gifts and weddings,Charity and tithe"},
            {"Leisure", "fun", "Entertainment,Subscriptions,Travel"},
            {"Work and farm", "invest", "Stock to resell,Business supplies,Delivery costs,Seed and fertiliser,Animal feed"},
            {"Fees", "other", "Bank charges,Taxes and penalties,Loan interest"},
            {"Not spending", "other", "Seller share,Own transfer,Cash withdrawal,Lent money,Debt payment,Savings and equb"}
    };
    public static final String[][] INCOME = {
            {"Employment", "salary", "Salary,Overtime,Bonus,Per diem,Internship pay"},
            {"Self-earned", "freelance", "Freelance,Side hustle,Resale commission,Commission,Daily labour,Driving and delivery,Tutoring,Online work,Tips"},
            {"Business", "shopping", "Business,Sales,Service fees,Home-made goods"},
            {"Farming", "food", "Crop sales,Livestock sales,Dairy and eggs"},
            {"Family", "gift", "Allowance,Family allowance,Household money,Remittance,Gift"},
            {"Education support", "education", "Scholarship,Stipend,Cost-sharing cash"},
            {"Public and community", "allowance", "Pension,Safety-net payment,Aid,Iddir payout"},
            {"Assets", "invest", "Rental income,Investments"},
            {"Not income", "other", "Money held for others,Own transfer,Borrowed money,Loan paid back,Savings withdrawal,Equb payout"}
    };
    public static final String[] COLORS = {"#EF6C00", "#6D4C41", "#1976D2", "#0277BD", "#C62828", "#5E35B1", "#D81B60", "#8E24AA", "#00897B", "#455A64", "#795548", "#757575"};

    private CategoryFamilies() {
    }

    public static String familyOf(String type, String name) {
        for (String[] family : "INCOME".equals(type) ? INCOME : EXPENSE) {
            for (String member : family[2].split(",")) {
                if (member.equals(name)) {
                    return family[0];
                }
            }
        }
        return "Yours";
    }
}
