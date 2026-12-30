package com.ariexpense.app.ui.components

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ReceiptLong
import androidx.compose.material.icons.automirrored.filled.TrendingUp
import androidx.compose.material.icons.automirrored.outlined.ReceiptLong
import androidx.compose.material.icons.automirrored.outlined.TrendingUp
import androidx.compose.material.icons.automirrored.rounded.ReceiptLong
import androidx.compose.material.icons.automirrored.rounded.TrendingUp
import androidx.compose.material.icons.automirrored.twotone.ReceiptLong
import androidx.compose.material.icons.automirrored.twotone.TrendingUp
import androidx.compose.material.icons.filled.AccountBalance
import androidx.compose.material.icons.filled.AccountBalanceWallet
import androidx.compose.material.icons.filled.CreditCard
import androidx.compose.material.icons.filled.Devices
import androidx.compose.material.icons.filled.DirectionsCar
import androidx.compose.material.icons.filled.DonutLarge
import androidx.compose.material.icons.filled.Flight
import androidx.compose.material.icons.filled.Handshake
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.MedicalServices
import androidx.compose.material.icons.filled.MoreHoriz
import androidx.compose.material.icons.filled.Movie
import androidx.compose.material.icons.filled.Payments
import androidx.compose.material.icons.filled.PieChart
import androidx.compose.material.icons.filled.Repeat
import androidx.compose.material.icons.filled.Restaurant
import androidx.compose.material.icons.filled.Savings
import androidx.compose.material.icons.filled.School
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.ShoppingBag
import androidx.compose.material.icons.filled.ShoppingBasket
import androidx.compose.material.icons.filled.SwapHoriz
import androidx.compose.material.icons.filled.WorkspacePremium
import androidx.compose.material.icons.outlined.AccountBalance
import androidx.compose.material.icons.outlined.AccountBalanceWallet
import androidx.compose.material.icons.outlined.CreditCard
import androidx.compose.material.icons.outlined.Devices
import androidx.compose.material.icons.outlined.DirectionsCar
import androidx.compose.material.icons.outlined.DonutLarge
import androidx.compose.material.icons.outlined.Flight
import androidx.compose.material.icons.outlined.Handshake
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.MedicalServices
import androidx.compose.material.icons.outlined.MoreHoriz
import androidx.compose.material.icons.outlined.Movie
import androidx.compose.material.icons.outlined.Payments
import androidx.compose.material.icons.outlined.PieChart
import androidx.compose.material.icons.outlined.Repeat
import androidx.compose.material.icons.outlined.Restaurant
import androidx.compose.material.icons.outlined.Savings
import androidx.compose.material.icons.outlined.School
import androidx.compose.material.icons.outlined.Shield
import androidx.compose.material.icons.outlined.ShoppingBag
import androidx.compose.material.icons.outlined.ShoppingBasket
import androidx.compose.material.icons.outlined.SwapHoriz
import androidx.compose.material.icons.outlined.WorkspacePremium
import androidx.compose.material.icons.rounded.AccountBalance
import androidx.compose.material.icons.rounded.AccountBalanceWallet
import androidx.compose.material.icons.rounded.CreditCard
import androidx.compose.material.icons.rounded.Devices
import androidx.compose.material.icons.rounded.DirectionsCar
import androidx.compose.material.icons.rounded.DonutLarge
import androidx.compose.material.icons.rounded.Flight
import androidx.compose.material.icons.rounded.Handshake
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.MedicalServices
import androidx.compose.material.icons.rounded.MoreHoriz
import androidx.compose.material.icons.rounded.Movie
import androidx.compose.material.icons.rounded.Payments
import androidx.compose.material.icons.rounded.PieChart
import androidx.compose.material.icons.rounded.Repeat
import androidx.compose.material.icons.rounded.Restaurant
import androidx.compose.material.icons.rounded.Savings
import androidx.compose.material.icons.rounded.School
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.ShoppingBag
import androidx.compose.material.icons.rounded.ShoppingBasket
import androidx.compose.material.icons.rounded.SwapHoriz
import androidx.compose.material.icons.rounded.WorkspacePremium
import androidx.compose.material.icons.twotone.AccountBalance
import androidx.compose.material.icons.twotone.AccountBalanceWallet
import androidx.compose.material.icons.twotone.CreditCard
import androidx.compose.material.icons.twotone.Devices
import androidx.compose.material.icons.twotone.DirectionsCar
import androidx.compose.material.icons.twotone.DonutLarge
import androidx.compose.material.icons.twotone.Flight
import androidx.compose.material.icons.twotone.Handshake
import androidx.compose.material.icons.twotone.Home
import androidx.compose.material.icons.twotone.MedicalServices
import androidx.compose.material.icons.twotone.MoreHoriz
import androidx.compose.material.icons.twotone.Movie
import androidx.compose.material.icons.twotone.Payments
import androidx.compose.material.icons.twotone.PieChart
import androidx.compose.material.icons.twotone.Repeat
import androidx.compose.material.icons.twotone.Restaurant
import androidx.compose.material.icons.twotone.Savings
import androidx.compose.material.icons.twotone.School
import androidx.compose.material.icons.twotone.Shield
import androidx.compose.material.icons.twotone.ShoppingBag
import androidx.compose.material.icons.twotone.ShoppingBasket
import androidx.compose.material.icons.twotone.SwapHoriz
import androidx.compose.material.icons.twotone.WorkspacePremium
import androidx.compose.ui.graphics.vector.ImageVector
import com.ariexpense.app.data.settings.IconStyle

object IconProvider {
    fun iconFor(key: String, style: IconStyle): ImageVector = when (style) {
        IconStyle.ROUNDED -> when (key) {
            "restaurant" -> Icons.Rounded.Restaurant
            "shopping_basket" -> Icons.Rounded.ShoppingBasket
            "home" -> Icons.Rounded.Home
            "directions_car" -> Icons.Rounded.DirectionsCar
            "shopping_bag" -> Icons.Rounded.ShoppingBag
            "movie" -> Icons.Rounded.Movie
            "medical_services" -> Icons.Rounded.MedicalServices
            "payments" -> Icons.Rounded.Payments
            "swap_horiz" -> Icons.Rounded.SwapHoriz
            "savings" -> Icons.Rounded.Savings
            "account_balance" -> Icons.Rounded.AccountBalance
            "trending_up" -> Icons.AutoMirrored.Rounded.TrendingUp
            "pie_chart" -> Icons.Rounded.PieChart
            "shield" -> Icons.Rounded.Shield
            "workspace_premium" -> Icons.Rounded.WorkspacePremium
            "credit_card" -> Icons.Rounded.CreditCard
            "receipt_long" -> Icons.AutoMirrored.Rounded.ReceiptLong
            "donut_large" -> Icons.Rounded.DonutLarge
            "wallet" -> Icons.Rounded.AccountBalanceWallet
            "more_horiz" -> Icons.Rounded.MoreHoriz
            "flight" -> Icons.Rounded.Flight
            "school" -> Icons.Rounded.School
            "devices" -> Icons.Rounded.Devices
            "repeat" -> Icons.Rounded.Repeat
            "handshake" -> Icons.Rounded.Handshake
            else -> Icons.Rounded.Payments
        }
        IconStyle.OUTLINED -> when (key) {
            "restaurant" -> Icons.Outlined.Restaurant
            "shopping_basket" -> Icons.Outlined.ShoppingBasket
            "home" -> Icons.Outlined.Home
            "directions_car" -> Icons.Outlined.DirectionsCar
            "shopping_bag" -> Icons.Outlined.ShoppingBag
            "movie" -> Icons.Outlined.Movie
            "medical_services" -> Icons.Outlined.MedicalServices
            "payments" -> Icons.Outlined.Payments
            "swap_horiz" -> Icons.Outlined.SwapHoriz
            "savings" -> Icons.Outlined.Savings
            "account_balance" -> Icons.Outlined.AccountBalance
            "trending_up" -> Icons.AutoMirrored.Outlined.TrendingUp
            "pie_chart" -> Icons.Outlined.PieChart
            "shield" -> Icons.Outlined.Shield
            "workspace_premium" -> Icons.Outlined.WorkspacePremium
            "credit_card" -> Icons.Outlined.CreditCard
            "receipt_long" -> Icons.AutoMirrored.Outlined.ReceiptLong
            "donut_large" -> Icons.Outlined.DonutLarge
            "wallet" -> Icons.Outlined.AccountBalanceWallet
            "more_horiz" -> Icons.Outlined.MoreHoriz
            "flight" -> Icons.Outlined.Flight
            "school" -> Icons.Outlined.School
            "devices" -> Icons.Outlined.Devices
            "repeat" -> Icons.Outlined.Repeat
            "handshake" -> Icons.Outlined.Handshake
            else -> Icons.Outlined.Payments
        }
        IconStyle.FILLED -> when (key) {
            "restaurant" -> Icons.Filled.Restaurant
            "shopping_basket" -> Icons.Filled.ShoppingBasket
            "home" -> Icons.Filled.Home
            "directions_car" -> Icons.Filled.DirectionsCar
            "shopping_bag" -> Icons.Filled.ShoppingBag
            "movie" -> Icons.Filled.Movie
            "medical_services" -> Icons.Filled.MedicalServices
            "payments" -> Icons.Filled.Payments
            "swap_horiz" -> Icons.Filled.SwapHoriz
            "savings" -> Icons.Filled.Savings
            "account_balance" -> Icons.Filled.AccountBalance
            "trending_up" -> Icons.AutoMirrored.Filled.TrendingUp
            "pie_chart" -> Icons.Filled.PieChart
            "shield" -> Icons.Filled.Shield
            "workspace_premium" -> Icons.Filled.WorkspacePremium
            "credit_card" -> Icons.Filled.CreditCard
            "receipt_long" -> Icons.AutoMirrored.Filled.ReceiptLong
            "donut_large" -> Icons.Filled.DonutLarge
            "wallet" -> Icons.Filled.AccountBalanceWallet
            "more_horiz" -> Icons.Filled.MoreHoriz
            "flight" -> Icons.Filled.Flight
            "school" -> Icons.Filled.School
            "devices" -> Icons.Filled.Devices
            "repeat" -> Icons.Filled.Repeat
            "handshake" -> Icons.Filled.Handshake
            else -> Icons.Filled.Payments
        }
        IconStyle.TWO_TONE -> when (key) {
            "restaurant" -> Icons.TwoTone.Restaurant
            "shopping_basket" -> Icons.TwoTone.ShoppingBasket
            "home" -> Icons.TwoTone.Home
            "directions_car" -> Icons.TwoTone.DirectionsCar
            "shopping_bag" -> Icons.TwoTone.ShoppingBag
            "movie" -> Icons.TwoTone.Movie
            "medical_services" -> Icons.TwoTone.MedicalServices
            "payments" -> Icons.TwoTone.Payments
            "swap_horiz" -> Icons.TwoTone.SwapHoriz
            "savings" -> Icons.TwoTone.Savings
            "account_balance" -> Icons.TwoTone.AccountBalance
            "trending_up" -> Icons.AutoMirrored.TwoTone.TrendingUp
            "pie_chart" -> Icons.TwoTone.PieChart
            "shield" -> Icons.TwoTone.Shield
            "workspace_premium" -> Icons.TwoTone.WorkspacePremium
            "credit_card" -> Icons.TwoTone.CreditCard
            "receipt_long" -> Icons.AutoMirrored.TwoTone.ReceiptLong
            "donut_large" -> Icons.TwoTone.DonutLarge
            "wallet" -> Icons.TwoTone.AccountBalanceWallet
            "more_horiz" -> Icons.TwoTone.MoreHoriz
            "flight" -> Icons.TwoTone.Flight
            "school" -> Icons.TwoTone.School
            "devices" -> Icons.TwoTone.Devices
            "repeat" -> Icons.TwoTone.Repeat
            "handshake" -> Icons.TwoTone.Handshake
            else -> Icons.TwoTone.Payments
        }
    }
}
