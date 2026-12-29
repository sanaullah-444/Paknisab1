package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.rounded.AutoStories
import androidx.compose.material.icons.rounded.EditNote
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material.icons.rounded.WorkspacePremium
import androidx.compose.material3.AssistChip
import androidx.compose.material3.AssistChipDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.model.ProvinceOption
import com.example.model.TeacherPostOption
import com.example.ui.MainTab
import com.example.ui.components.ProvinceDropdownBar
import com.example.ui.theme.UstadUrduFontFamily

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun HomeScreen(
    selectedProvince: ProvinceOption,
    selectedPost: TeacherPostOption,
    isUrduUi: Boolean,
    bookCount: Int,
    paperCount: Int,
    mockCount: Int,
    onProvinceSelected: (ProvinceOption) -> Unit,
    onNavigateTab: (MainTab) -> Unit,
    onSelectPostAndOpenPrep: (TeacherPostOption) -> Unit,
) {
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        item {
            ProvinceDropdownBar(
                selectedProvince = selectedProvince,
                isUrduUi = isUrduUi,
                onProvinceSelected = onProvinceSelected,
            )
        }

        item {
            Card(
                shape = RoundedCornerShape(24.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.2f)),
                elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(160.dp),
                ) {
                    Image(
                        painter = painterResource(id = R.drawable.img_ustad_hero),
                        contentDescription = "PakNisab platform banner",
                        modifier = Modifier.fillMaxSize(),
                        contentScale = ContentScale.Crop,
                    )
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(
                                Brush.horizontalGradient(
                                    colors = listOf(
                                        MaterialTheme.colorScheme.primary.copy(alpha = 0.92f),
                                        MaterialTheme.colorScheme.primary.copy(alpha = 0.56f),
                                    )
                                )
                            )
                            .padding(18.dp),
                    ) {
                        Column(
                            modifier = Modifier.align(Alignment.CenterStart),
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Surface(
                                color = MaterialTheme.colorScheme.secondary,
                                shape = RoundedCornerShape(50),
                            ) {
                                Text(
                                    text = "${selectedProvince.boardName} • ${selectedProvince.examAuthority}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSecondary,
                                    fontWeight = FontWeight.SemiBold,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                                )
                            }
                            Text(
                                text = if (isUrduUi) {
                                    "درسی کتب، پیپرز اور اساتذہ بھرتی کی تیاری"
                                } else {
                                    "Books, Papers & Teacher Prep"
                                },
                                style = if (isUrduUi) {
                                    MaterialTheme.typography.titleLarge.copy(fontFamily = UstadUrduFontFamily)
                                } else {
                                    MaterialTheme.typography.titleLarge
                                },
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onPrimary,
                            )
                            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                QuickStatPill("$bookCount", if (isUrduUi) "کتب" else "Books")
                                QuickStatPill("$paperCount", if (isUrduUi) "پیپرز" else "Papers")
                                QuickStatPill("$mockCount", if (isUrduUi) "ٹیسٹ" else "Mocks")
                            }
                        }
                    }
                }
            }
        }

        item {
            Text(
                text = if (isUrduUi) "آسان مینو" else "Quick Actions",
                style = if (isUrduUi) {
                    MaterialTheme.typography.titleMedium.copy(fontFamily = UstadUrduFontFamily)
                } else {
                    MaterialTheme.typography.titleMedium
                },
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onBackground,
            )
        }

        item {
            BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
                val twoColumns = maxWidth >= 340.dp
                if (twoColumns) {
                    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            HomeActionTile(
                                title = "Books",
                                subtitle = if (isUrduUi) "جماعت اول تا دہم کتب" else "Class 1–10 Textbooks",
                                icon = Icons.Rounded.AutoStories,
                                badgeColor = MaterialTheme.colorScheme.primaryContainer,
                                badgeContentColor = MaterialTheme.colorScheme.onPrimaryContainer,
                                borderColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.25f),
                                testTag = "home_card_books",
                                isUrduUi = false,
                                onClick = { onNavigateTab(MainTab.BOOKS) },
                                modifier = Modifier.weight(1f),
                            )
                            HomeActionTile(
                                title = if (isUrduUi) "پیپر بنائیں" else "Paper Maker",
                                subtitle = if (isUrduUi) "MCQs اور سوالات + PDF" else "Exam papers & key",
                                icon = Icons.Rounded.EditNote,
                                badgeColor = MaterialTheme.colorScheme.secondaryContainer,
                                badgeContentColor = MaterialTheme.colorScheme.onSecondaryContainer,
                                borderColor = MaterialTheme.colorScheme.secondary.copy(alpha = 0.28f),
                                testTag = "home_card_papers",
                                isUrduUi = isUrduUi,
                                onClick = { onNavigateTab(MainTab.PAPERS) },
                                modifier = Modifier.weight(1f),
                            )
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            HomeActionTile(
                                title = if (isUrduUi) "بھرتی کی تیاری" else "Teacher Prep",
                                subtitle = if (isUrduUi) "PST, CT, AT, TT, DM, SST" else "Notes & ETEA syllabus",
                                icon = Icons.Rounded.WorkspacePremium,
                                badgeColor = MaterialTheme.colorScheme.tertiaryContainer,
                                badgeContentColor = MaterialTheme.colorScheme.onTertiaryContainer,
                                borderColor = MaterialTheme.colorScheme.tertiary.copy(alpha = 0.28f),
                                testTag = "home_card_prep",
                                isUrduUi = isUrduUi,
                                onClick = { onNavigateTab(MainTab.PREP) },
                                modifier = Modifier.weight(1f),
                            )
                            HomeActionTile(
                                title = if (isUrduUi) "فرضی ٹیسٹ" else "Mock Tests",
                                subtitle = if (isUrduUi) "ٹائمر اور فوری رزلٹ" else "Timed MCQs & score",
                                icon = Icons.Rounded.Timer,
                                badgeColor = MaterialTheme.colorScheme.surfaceVariant,
                                badgeContentColor = MaterialTheme.colorScheme.primary,
                                borderColor = MaterialTheme.colorScheme.outlineVariant,
                                testTag = "home_card_mock",
                                isUrduUi = isUrduUi,
                                onClick = { onNavigateTab(MainTab.PREP) },
                                modifier = Modifier.weight(1f),
                            )
                        }
                    }
                } else {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        HomeActionTile(
                            title = "Books",
                            subtitle = if (isUrduUi) "جماعت اول تا دہم کتب" else "Class 1–10 Textbooks",
                            icon = Icons.Rounded.AutoStories,
                            badgeColor = MaterialTheme.colorScheme.primaryContainer,
                            badgeContentColor = MaterialTheme.colorScheme.onPrimaryContainer,
                            borderColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.25f),
                            testTag = "home_card_books",
                            isUrduUi = false,
                            onClick = { onNavigateTab(MainTab.BOOKS) },
                            modifier = Modifier.fillMaxWidth(),
                        )
                        HomeActionTile(
                            title = if (isUrduUi) "پیپر بنائیں" else "Paper Maker",
                            subtitle = if (isUrduUi) "MCQs اور سوالات + PDF" else "Exam papers & key",
                            icon = Icons.Rounded.EditNote,
                            badgeColor = MaterialTheme.colorScheme.secondaryContainer,
                            badgeContentColor = MaterialTheme.colorScheme.onSecondaryContainer,
                            borderColor = MaterialTheme.colorScheme.secondary.copy(alpha = 0.28f),
                            testTag = "home_card_papers",
                            isUrduUi = isUrduUi,
                            onClick = { onNavigateTab(MainTab.PAPERS) },
                            modifier = Modifier.fillMaxWidth(),
                        )
                        HomeActionTile(
                            title = if (isUrduUi) "بھرتی کی تیاری" else "Teacher Prep",
                            subtitle = if (isUrduUi) "PST, CT, AT, TT, DM, SST" else "Notes & ETEA syllabus",
                            icon = Icons.Rounded.WorkspacePremium,
                            badgeColor = MaterialTheme.colorScheme.tertiaryContainer,
                            badgeContentColor = MaterialTheme.colorScheme.onTertiaryContainer,
                            borderColor = MaterialTheme.colorScheme.tertiary.copy(alpha = 0.28f),
                            testTag = "home_card_prep",
                            isUrduUi = isUrduUi,
                            onClick = { onNavigateTab(MainTab.PREP) },
                            modifier = Modifier.fillMaxWidth(),
                        )
                        HomeActionTile(
                            title = if (isUrduUi) "فرضی ٹیسٹ" else "Mock Tests",
                            subtitle = if (isUrduUi) "ٹائمر اور فوری رزلٹ" else "Timed MCQs & score",
                            icon = Icons.Rounded.Timer,
                            badgeColor = MaterialTheme.colorScheme.surfaceVariant,
                            badgeContentColor = MaterialTheme.colorScheme.primary,
                            borderColor = MaterialTheme.colorScheme.outlineVariant,
                            testTag = "home_card_mock",
                            isUrduUi = isUrduUi,
                            onClick = { onNavigateTab(MainTab.PREP) },
                            modifier = Modifier.fillMaxWidth(),
                        )
                    }
                }
            }
        }

        item {
            Card(
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = if (isUrduUi) {
                                    "اساتذہ بھرتی آسامیاں (${selectedProvince.examAuthority})"
                                } else {
                                    "Teacher Recruitment Cadres (${selectedProvince.examAuthority})"
                                },
                                style = if (isUrduUi) {
                                    MaterialTheme.typography.titleSmall.copy(fontFamily = UstadUrduFontFamily)
                                } else {
                                    MaterialTheme.typography.titleSmall
                                },
                                fontWeight = FontWeight.Bold,
                            )
                            Text(
                                text = if (isUrduUi) {
                                    "نوٹس اور فرضی ٹیسٹ کے لیے پوسٹ منتخب کریں"
                                } else {
                                    "Tap any post for syllabus notes & timed mock tests"
                                },
                                style = if (isUrduUi) {
                                    MaterialTheme.typography.bodySmall.copy(fontFamily = UstadUrduFontFamily)
                                } else {
                                    MaterialTheme.typography.bodySmall
                                },
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }

                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        TeacherPostOption.entries.forEach { post ->
                            val isSelected = post == selectedPost
                            AssistChip(
                                onClick = { onSelectPostAndOpenPrep(post) },
                                label = {
                                    Text(
                                        text = "${post.shortTitle} (${post.bps})",
                                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                    )
                                },
                                colors = AssistChipDefaults.assistChipColors(
                                    containerColor = if (isSelected) {
                                        MaterialTheme.colorScheme.primaryContainer
                                    } else {
                                        MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f)
                                    },
                                    labelColor = if (isSelected) {
                                        MaterialTheme.colorScheme.onPrimaryContainer
                                    } else {
                                        MaterialTheme.colorScheme.onSurface
                                    },
                                ),
                                modifier = Modifier.testTag("home_post_chip_${post.code}"),
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun QuickStatPill(value: String, label: String) {
    Surface(
        color = MaterialTheme.colorScheme.surface.copy(alpha = 0.2f),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.25f)),
        shape = RoundedCornerShape(10.dp),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(5.dp),
        ) {
            Text(
                text = value,
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onPrimary,
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.92f),
            )
        }
    }
}

@Composable
private fun HomeActionTile(
    title: String,
    subtitle: String,
    icon: ImageVector,
    badgeColor: Color,
    badgeContentColor: Color,
    borderColor: Color,
    testTag: String,
    isUrduUi: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Card(
        onClick = onClick,
        modifier = modifier.testTag(testTag),
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, borderColor),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Box(
                    modifier = Modifier
                        .size(44.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .background(badgeColor),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = icon,
                        contentDescription = title,
                        tint = badgeContentColor,
                        modifier = Modifier.size(24.dp),
                    )
                }
                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.ArrowForward,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(18.dp),
                )
            }
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = title,
                    style = if (isUrduUi) {
                        MaterialTheme.typography.titleMedium.copy(fontFamily = UstadUrduFontFamily)
                    } else {
                        MaterialTheme.typography.titleMedium
                    },
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = subtitle,
                    style = if (isUrduUi) {
                        MaterialTheme.typography.bodySmall.copy(fontFamily = UstadUrduFontFamily)
                    } else {
                        MaterialTheme.typography.bodySmall
                    },
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}
