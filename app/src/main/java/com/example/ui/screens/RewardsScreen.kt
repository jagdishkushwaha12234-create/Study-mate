package com.example.ui.screens

import androidx.compose.animation.*
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.BadgeItem
import com.example.data.model.RewardItem
import com.example.data.model.UserProfile
import com.example.ui.theme.*

@Composable
fun RewardsScreen(
    profile: UserProfile,
    onRedeemReward: (RewardItem) -> Unit,
    onBack: () -> Unit
) {
    var selectedTab by remember { mutableIntStateOf(0) } // 0: Rewards Store, 1: Badges, 2: How to Earn

    val rewardCatalog = remember {
        mutableStateListOf(
            RewardItem("r_1", "Midnight Chalkboard Theme", "Deep OLED chalkboard canvas with neon chalk", 300, "Theme", "🎨"),
            RewardItem("r_2", "Golden Scholar Owl Avatar", "Special animated owl profile avatar", 400, "Avatar", "🦉"),
            RewardItem("r_3", "Premium Science Revision Pack", "High-yield formulas, mind-maps and diagrams", 500, "RevisionPack", "🧪"),
            RewardItem("r_4", "Math Formula Quick Deck", "50 active recall cards for Class 10 Board prep", 350, "Practice", "📐"),
            RewardItem("r_5", "Extra High-Thinking Tokens", "5 extra deep reasoning sessions with Gemini 3.1 Pro", 600, "Practice", "🧠")
        )
    }

    val badges = listOf(
        BadgeItem("first_lesson", "First Step", "Complete your first AI tutor session", "🏆", true, "Unlocked"),
        BadgeItem("streak_3", "Flame Starter", "Maintain a 3-day learning streak", "🔥", profile.streak >= 3, if (profile.streak >= 3) "Unlocked" else "In Progress"),
        BadgeItem("streak_7", "Unstoppable", "Reach a 7-day learning streak", "⚡", profile.streak >= 7, if (profile.streak >= 7) "Unlocked" else "Need 7 Days"),
        BadgeItem("first_100_xp", "Century Club", "Earn 100 total XP", "⭐", profile.xp >= 100, if (profile.xp >= 100) "Unlocked" else "Need 100 XP"),
        BadgeItem("xp_master_500", "Study Champion", "Accumulate 500 total XP", "👑", profile.xp >= 500, if (profile.xp >= 500) "Unlocked" else "Need 500 XP"),
        BadgeItem("accuracy_90", "Sharpshooter", "Score 90%+ in a practice quiz", "🎯", true, "Unlocked")
    )

    var purchaseSuccessMessage by remember { mutableStateOf<String?>(null) }

    Surface(
        modifier = Modifier
            .fillMaxSize()
            .statusBarsPadding(),
        color = MaterialTheme.colorScheme.background
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            // Header Bar
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(onClick = onBack, modifier = Modifier.testTag("rewards_back_button")) {
                    Icon(Icons.Default.ArrowBack, contentDescription = "Back")
                }
                Spacer(modifier = Modifier.width(4.dp))
                Text(
                    text = "Rewards & Achievements",
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold
                )
            }

            // Gamification Wallet Banner
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 6.dp),
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(containerColor = Color.Transparent)
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(
                            Brush.linearGradient(
                                listOf(Color(0xFF312E81), Color(0xFF4F46E5))
                            )
                        )
                        .padding(20.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceAround,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text("⭐ XP BALANCE", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = AmberStarLight)
                            Spacer(modifier = Modifier.height(4.dp))
                            Text("${profile.xp}", fontSize = 32.sp, fontWeight = FontWeight.ExtraBold, color = Color.White)
                            Text("Student Points", fontSize = 11.sp, color = Color.White.copy(alpha = 0.8f))
                        }

                        Box(modifier = Modifier.width(1.dp).height(50.dp).background(Color.White.copy(alpha = 0.2f)))

                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text("🔥 ACTIVE STREAK", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = AmberStarLight)
                            Spacer(modifier = Modifier.height(4.dp))
                            Text("${profile.streak} Days", fontSize = 32.sp, fontWeight = FontWeight.ExtraBold, color = Color.White)
                            Text("Keep it burning!", fontSize = 11.sp, color = Color.White.copy(alpha = 0.8f))
                        }
                    }
                }
            }

            if (purchaseSuccessMessage != null) {
                Surface(
                    color = XpGreenContainer,
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 6.dp),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Text(
                        text = purchaseSuccessMessage!!,
                        color = XpGreenDark,
                        fontWeight = FontWeight.Bold,
                        fontSize = 13.sp,
                        modifier = Modifier.padding(12.dp),
                        textAlign = TextAlign.Center
                    )
                }
            }

            // Tabs: Store | Badges | How to Earn
            TabRow(
                selectedTabIndex = selectedTab,
                containerColor = MaterialTheme.colorScheme.background,
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)
            ) {
                Tab(
                    selected = selectedTab == 0,
                    onClick = { selectedTab = 0 },
                    text = { Text("Store 🛍️", fontWeight = FontWeight.Bold) }
                )
                Tab(
                    selected = selectedTab == 1,
                    onClick = { selectedTab = 1 },
                    text = { Text("Badges 🏆", fontWeight = FontWeight.Bold) }
                )
                Tab(
                    selected = selectedTab == 2,
                    onClick = { selectedTab = 2 },
                    text = { Text("Earn XP ⚡", fontWeight = FontWeight.Bold) }
                )
            }

            // Tab Content
            when (selectedTab) {
                0 -> {
                    // Rewards Store Catalog
                    LazyColumn(
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f)
                            .padding(horizontal = 16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                        contentPadding = PaddingValues(top = 8.dp, bottom = 80.dp)
                    ) {
                        items(rewardCatalog) { item ->
                            val canAfford = profile.xp >= item.costXp
                            Card(
                                modifier = Modifier.fillMaxWidth().testTag("reward_item_${item.id}"),
                                shape = RoundedCornerShape(16.dp),
                                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                                border = BorderStroke(1.dp, BorderLight)
                            ) {
                                Row(
                                    modifier = Modifier.padding(16.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(46.dp)
                                            .clip(RoundedCornerShape(14.dp))
                                            .background(IndigoContainer),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Text(item.iconEmoji, fontSize = 24.sp)
                                    }

                                    Spacer(modifier = Modifier.width(14.dp))

                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(item.title, fontWeight = FontWeight.Bold, fontSize = 15.sp)
                                        Text(item.description, fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                        Spacer(modifier = Modifier.height(4.dp))
                                        Text("${item.costXp} XP", fontWeight = FontWeight.Bold, fontSize = 13.sp, color = AmberStar)
                                    }

                                    Button(
                                        onClick = {
                                            if (canAfford) {
                                                onRedeemReward(item)
                                                purchaseSuccessMessage = "🎉 Successfully unlocked ${item.title}!"
                                            }
                                        },
                                        enabled = canAfford,
                                        shape = RoundedCornerShape(12.dp),
                                        colors = ButtonDefaults.buttonColors(containerColor = if (canAfford) IndigoPrimary else Color.Gray),
                                        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 6.dp),
                                        modifier = Modifier.testTag("redeem_${item.id}")
                                    ) {
                                        Text(if (canAfford) "Redeem" else "Need XP", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                                    }
                                }
                            }
                        }
                    }
                }

                1 -> {
                    // Badges Grid
                    LazyColumn(
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f)
                            .padding(horizontal = 16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                        contentPadding = PaddingValues(top = 8.dp, bottom = 80.dp)
                    ) {
                        items(badges) { badge ->
                            Card(
                                modifier = Modifier.fillMaxWidth(),
                                shape = RoundedCornerShape(16.dp),
                                colors = CardDefaults.cardColors(
                                    containerColor = if (badge.isUnlocked) MaterialTheme.colorScheme.surface else Color(0xFFF8FAFC)
                                ),
                                border = BorderStroke(1.dp, if (badge.isUnlocked) IndigoPrimary.copy(alpha = 0.3f) else BorderLight)
                            ) {
                                Row(
                                    modifier = Modifier.padding(16.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(46.dp)
                                            .clip(CircleShape)
                                            .background(if (badge.isUnlocked) AmberStarLight else Color(0xFFE2E8F0)),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Text(badge.iconEmoji, fontSize = 24.sp)
                                    }

                                    Spacer(modifier = Modifier.width(14.dp))

                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(badge.title, fontWeight = FontWeight.Bold, fontSize = 15.sp)
                                        Text(badge.description, fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    }

                                    Surface(
                                        shape = RoundedCornerShape(10.dp),
                                        color = if (badge.isUnlocked) XpGreenContainer else Color(0xFFE2E8F0)
                                    ) {
                                        Text(
                                            text = badge.unlockedAt,
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 11.sp,
                                            color = if (badge.isUnlocked) XpGreenDark else Color.Gray,
                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                2 -> {
                    // How to Earn XP Rules
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f)
                            .padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        EarnRuleCard("✍️", "Solve a practice question", "+10 XP")
                        EarnRuleCard("🎯", "Solve a hard difficulty question", "+20 XP")
                        EarnRuleCard("🏆", "Complete daily study mission", "+50 XP")
                        EarnRuleCard("🤖", "Complete AI tutor session", "+25 XP")
                        EarnRuleCard("🧠", "Review flashcards active recall", "+10 XP")
                        EarnRuleCard("🔥", "Maintain daily study streak", "Daily Multiplier")
                    }
                }
            }
        }
    }
}

@Composable
fun EarnRuleCard(emoji: String, action: String, xp: String) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(14.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, BorderLight)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(emoji, fontSize = 22.sp)
                Spacer(modifier = Modifier.width(12.dp))
                Text(action, fontWeight = FontWeight.SemiBold, fontSize = 14.sp)
            }
            Text(xp, fontWeight = FontWeight.Bold, fontSize = 14.sp, color = XpGreenDark)
        }
    }
}
