package com.example.mindbridge.ui.importantpeople

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.mindbridge.ui.theme.MindbridgeTheme
import com.example.mindbridge.ui.theme.ThemeManager

val ImpPeopleBackground get() = ThemeManager.appBackground
val ImpPeopleTealPrimary get() = ThemeManager.primaryColor
val ImpPeopleTextDark get() = ThemeManager.textDark
val ImpPeopleTextGray get() = ThemeManager.textMuted
val ImpPeopleCardBlueBg get() = ThemeManager.cardBlueBg
val ImpPeopleMintBg get() = ThemeManager.cardMintBg
val ImpPeopleYellowBg get() = ThemeManager.cardYellowBg

@Composable
fun ImportantPeopleScreen(
    viewModel: ImportantPeopleViewModel = viewModel(),
    onBackClick: () -> Unit = {},
    onHomeClick: () -> Unit = {},
    onMemoriesClick: () -> Unit = {},
    onActivitiesClick: () -> Unit = {},
    onProfileClick: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()

    if (state.showAddDialog) {
        AlertDialog(
            onDismissRequest = { viewModel.dismissAddDialog() },
            title = {
                Text(
                    text = "Add Important Person",
                    fontWeight = FontWeight.Bold,
                    fontSize = 18.sp,
                    color = Color.Black
                )
            },
            text = {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    OutlinedTextField(
                        value = state.newPersonName,
                        onValueChange = { viewModel.onNewNameChanged(it) },
                        label = { Text("Name", color = Color.Black) },
                        textStyle = LocalTextStyle.current.copy(color = Color.Black, fontSize = 15.sp),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedTextColor = Color.Black,
                            unfocusedTextColor = Color.Black,
                            focusedBorderColor = ImpPeopleTealPrimary,
                            unfocusedBorderColor = Color(0xFFB0BEC5),
                            focusedLabelColor = Color.Black,
                            unfocusedLabelColor = Color(0xFF444444),
                            cursorColor = ImpPeopleTealPrimary
                        ),
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = state.newPersonRelation,
                        onValueChange = { viewModel.onNewRelationChanged(it) },
                        label = { Text("Relationship", color = Color.Black) },
                        textStyle = LocalTextStyle.current.copy(color = Color.Black, fontSize = 15.sp),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedTextColor = Color.Black,
                            unfocusedTextColor = Color.Black,
                            focusedBorderColor = ImpPeopleTealPrimary,
                            unfocusedBorderColor = Color(0xFFB0BEC5),
                            focusedLabelColor = Color.Black,
                            unfocusedLabelColor = Color(0xFF444444),
                            cursorColor = ImpPeopleTealPrimary
                        ),
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = state.newPersonNotes,
                        onValueChange = { viewModel.onNewNotesChanged(it) },
                        label = { Text("Notes (e.g. afternoon calls)", color = Color.Black) },
                        textStyle = LocalTextStyle.current.copy(color = Color.Black, fontSize = 15.sp),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedTextColor = Color.Black,
                            unfocusedTextColor = Color.Black,
                            focusedBorderColor = ImpPeopleTealPrimary,
                            unfocusedBorderColor = Color(0xFFB0BEC5),
                            focusedLabelColor = Color.Black,
                            unfocusedLabelColor = Color(0xFF444444),
                            cursorColor = ImpPeopleTealPrimary
                        ),
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = { viewModel.saveNewPerson() },
                    colors = ButtonDefaults.buttonColors(containerColor = ImpPeopleMintBg),
                    border = BorderStroke(1.5.dp, ImpPeopleTealPrimary),
                    shape = RoundedCornerShape(10.dp)
                ) {
                    Text("Add", color = Color.Black, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { viewModel.dismissAddDialog() }) {
                    Text("Cancel", color = Color.Black, fontWeight = FontWeight.Medium)
                }
            },
            containerColor = Color.White,
            shape = RoundedCornerShape(20.dp)
        )
    }

    Scaffold(
        modifier = modifier.fillMaxSize(),
        containerColor = Color.Transparent,
        bottomBar = {
            ImpPeopleBottomBar(
                selectedTab = state.selectedTab,
                onHomeClick = onHomeClick,
                onMemoriesClick = onMemoriesClick,
                onActivitiesClick = onActivitiesClick,
                onProfileClick = onProfileClick
            )
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .verticalScroll(rememberScrollState())
                .padding(20.dp)
        ) {
            // Top Bar: Back arrow and "People in My Life" title
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(onClick = onBackClick, modifier = Modifier.size(24.dp)) {
                    Text(text = "←", fontSize = 20.sp, color = Color.White, fontWeight = FontWeight.Bold)
                }
                Spacer(modifier = Modifier.width(16.dp))
                Text(
                    text = "People in My Life",
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color.White
                )
            }

            Spacer(modifier = Modifier.height(12.dp))

            // Subtitle
            Text(
                text = "The people who make everyday life special.",
                fontSize = 13.sp,
                color = Color(0xFFB8F0E5)
            )

            Spacer(modifier = Modifier.height(16.dp))

            // People Cards List
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                state.people.forEach { person ->
                    PersonCard(
                        person = person,
                        onEditClick = { viewModel.editPerson(person.id) },
                        onRemoveClick = { viewModel.removePerson(person.id) }
                    )
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            // Add a Person Button
            Button(
                onClick = { viewModel.addPerson() },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp),
                shape = RoundedCornerShape(14.dp),
                border = BorderStroke(1.5.dp, ImpPeopleTealPrimary),
                colors = ButtonDefaults.buttonColors(containerColor = ImpPeopleMintBg)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(text = "+", fontSize = 20.sp, fontWeight = FontWeight.Bold, color = Color.Black)
                    Text(
                        text = "Add a Person",
                        fontSize = 16.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color.Black
                    )
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            // Confirmation Example Card (Yellow bg)
            if (state.showConfirmation) {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = ImpPeopleYellowBg),
                    elevation = CardDefaults.cardElevation(defaultElevation = 0.5.dp)
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp)
                    ) {
                        Text(
                            text = "Confirmation example",
                            fontSize = 11.sp,
                            color = ImpPeopleTextGray,
                            fontWeight = FontWeight.Medium
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = "Remove ${state.confirmationName} from this list?",
                            fontSize = 15.sp,
                            fontWeight = FontWeight.Bold,
                            color = ImpPeopleTextDark
                        )
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = "Your saved memories will stay here.",
                            fontSize = 12.sp,
                            color = ImpPeopleTextGray
                        )

                        Spacer(modifier = Modifier.height(16.dp))

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            OutlinedButton(
                                onClick = { viewModel.dismissConfirmation() },
                                modifier = Modifier
                                    .weight(1f)
                                    .height(46.dp),
                                shape = RoundedCornerShape(12.dp),
                                border = BorderStroke(1.dp, Color(0xFFD8E2DC)),
                                colors = ButtonDefaults.outlinedButtonColors(containerColor = Color.White)
                            ) {
                                Text(
                                    text = "Keep person",
                                    fontSize = 14.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = ImpPeopleTextDark
                                )
                            }

                            Button(
                                onClick = { viewModel.removePerson("3") },
                                modifier = Modifier
                                    .weight(1f)
                                    .height(46.dp),
                                shape = RoundedCornerShape(12.dp),
                                colors = ButtonDefaults.buttonColors(containerColor = ImpPeopleTealPrimary)
                            ) {
                                Text(
                                    text = "Remove",
                                    fontSize = 14.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = Color.White
                                )
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(16.dp))
            }

            // Footer note
            Text(
                text = "Keep your loved ones and emergency contacts up to date",
                fontSize = 11.sp,
                color = Color(0xFFB8F0E5),
                textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth()
            )

            Spacer(modifier = Modifier.height(24.dp))
        }
    }
}

@Composable
fun PersonCard(
    person: PersonItem,
    onEditClick: () -> Unit,
    onRemoveClick: () -> Unit
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(14.dp),
        border = BorderStroke(1.2.dp, ThemeManager.glassyCardBorder),
        colors = CardDefaults.cardColors(containerColor = Color.Transparent),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(ThemeManager.glassyCardBackground)
                .padding(16.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.weight(1f)
            ) {
                Box(
                    modifier = Modifier
                        .size(42.dp)
                        .background(ThemeManager.glassyTileBackground, CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    Text(text = "👤", fontSize = 20.sp)
                }

                Spacer(modifier = Modifier.width(12.dp))

                Column {
                    Text(
                        text = person.name,
                        fontSize = 16.sp,
                        fontWeight = FontWeight.Bold,
                        color = ThemeManager.glassyTextDark
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = person.relationship,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = ThemeManager.glassyTextMedium
                    )
                    Spacer(modifier = Modifier.height(1.dp))
                    Text(
                        text = person.notes,
                        fontSize = 12.sp,
                        color = ThemeManager.glassyTextMuted
                    )
                }
            }

            Spacer(modifier = Modifier.width(8.dp))

            Column(
                horizontalAlignment = Alignment.End,
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Text(
                    text = "Edit",
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Bold,
                    color = ImpPeopleTealPrimary,
                    modifier = Modifier.clickable(onClick = onEditClick)
                )
                Text(
                    text = "Remove",
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Medium,
                    color = ThemeManager.glassyTextMuted,
                    modifier = Modifier.clickable(onClick = onRemoveClick)
                )
            }
        }
    }
}

@Composable
fun ImpPeopleBottomBar(
    selectedTab: Int,
    onHomeClick: () -> Unit = {},
    onMemoriesClick: () -> Unit = {},
    onActivitiesClick: () -> Unit = {},
    onProfileClick: () -> Unit = {}
) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        color = ThemeManager.navBarBackground,
        shadowElevation = 8.dp
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 10.dp, horizontal = 16.dp),
            horizontalArrangement = Arrangement.SpaceAround,
            verticalAlignment = Alignment.CenterVertically
        ) {
            ImpPeopleBottomBarItem(icon = "🏠", label = "Home", isSelected = selectedTab == 0, onClick = onHomeClick)
            ImpPeopleBottomBarItem(icon = "🖼️", label = "Memories", isSelected = selectedTab == 1, onClick = onMemoriesClick)
            ImpPeopleBottomBarItem(icon = "🧩", label = "Activities", isSelected = selectedTab == 2, onClick = onActivitiesClick)
            ImpPeopleBottomBarItem(icon = "👤", label = "Profile", isSelected = selectedTab == 3, onClick = onProfileClick)
        }
    }
}

@Composable
fun ImpPeopleBottomBarItem(
    icon: String,
    label: String,
    isSelected: Boolean,
    onClick: () -> Unit = {}
) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier
            .clip(RoundedCornerShape(16.dp))
            .background(if (isSelected) ThemeManager.navPillSelectedBg else Color.Transparent)
            .clickable(onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 6.dp)
    ) {
        Text(text = icon, fontSize = 18.sp)
        Spacer(modifier = Modifier.height(2.dp))
        Text(
            text = label,
            fontSize = 11.sp,
            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
            color = if (isSelected) ThemeManager.navItemSelectedColor else ThemeManager.navItemUnselectedColor
        )
    }
}

@Preview(showBackground = true, showSystemUi = true)
@Composable
fun ImportantPeopleScreenPreview() {
    MindbridgeTheme {
        ImportantPeopleScreen()
    }
}
