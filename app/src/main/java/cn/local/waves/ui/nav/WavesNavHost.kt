package cn.local.waves.ui.nav

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.navigation.NavHostController
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.navArgument
import cn.local.waves.data.Role
import cn.local.waves.core.Flags
import cn.local.waves.ui.account.AccountScreen
import cn.local.waves.ui.challenge.ChallengeTab
import cn.local.waves.ui.character.CharacterDetailScreen
import cn.local.waves.ui.character.CharacterListScreen
import cn.local.waves.ui.diag.DiagScreen
import cn.local.waves.ui.echo.EchoToolScreen
import cn.local.waves.ui.gacha.GachaTab
import cn.local.waves.ui.home.HomeScreen
import cn.local.waves.ui.news.NewsDetailScreen
import cn.local.waves.ui.news.NewsScreen
import cn.local.waves.ui.rank.OneCharScreen
import cn.local.waves.ui.rank.RankAuthScreen
import cn.local.waves.ui.rank.RankBoardScreen
import cn.local.waves.ui.rank.RankHubScreen
import cn.local.waves.ui.echo.EchoScoreScreen
import cn.local.waves.ui.tools.CalculatorScreen
import cn.local.waves.ui.tools.RedeemScreen
import cn.local.waves.ui.tools.ResourceBriefScreen
import cn.local.waves.ui.tools.ToolsHubScreen
import cn.local.waves.ui.wiki.WikiEntryScreen
import cn.local.waves.ui.wiki.WikiListScreen
import cn.local.waves.ui.wiki.WikiScreen

@Composable
fun WavesNavHost(
    navController: NavHostController,
    current: Role,
    roles: List<Role>,
    modifier: Modifier = Modifier,
) {
    NavHost(navController = navController, startDestination = Routes.HOME, modifier = modifier) {
        composable(Routes.HOME) {
            HomeScreen(role = current)
        }

        composable(Routes.CHARACTERS) {
            CharacterListScreen(
                roleId = current.roleId,
                onOpen = { charId -> navController.navigate(Routes.characterDetail(charId)) },
            )
        }

        composable(
            route = Routes.CHARACTER_DETAIL,
            arguments = listOf(navArgument(Routes.ARG_CHAR_ID) { type = NavType.StringType }),
        ) { entry ->
            CharacterDetailScreen(
                charId = entry.arguments?.getString(Routes.ARG_CHAR_ID).orEmpty(),
                onBack = { navController.popBackStack() },
                onOpenEcho = if (Flags.ECHO_ENGINE) {
                    {
                        navController.navigate(Routes.echoTool(entry.arguments?.getString(Routes.ARG_CHAR_ID).orEmpty()))
                    }
                } else {
                    null
                },
            )
        }

        composable(Routes.CHALLENGES) {
            ChallengeTab()
        }

        composable(Routes.GACHA) {
            GachaTab(uid = current.roleId)
        }

        composable(Routes.ME) {
            AccountScreen(
                roles = roles,
                current = current,
                onOpenDiag = { navController.navigate(Routes.DIAG) },
                onOpenTools = { navController.navigate(Routes.TOOLS) },
                onOpenSettings = { navController.navigate(Routes.SETTINGS) },
            )
        }

        composable(Routes.SETTINGS) {
            cn.local.waves.ui.settings.SettingsScreen(onBack = { navController.popBackStack() })
        }

        composable(Routes.DIAG) {
            DiagScreen(onBack = { navController.popBackStack() })
        }

        composable(Routes.TOOLS) {
            ToolsHubScreen(
                onBack = { navController.popBackStack() },
                onOpen = { route -> navController.navigate(route) },
            )
        }

        composable(Routes.NEWS) {
            NewsScreen(
                onBack = { navController.popBackStack() },
                onOpen = { postId -> navController.navigate(Routes.newsDetail(postId)) },
            )
        }

        composable(
            route = Routes.NEWS_DETAIL,
            arguments = listOf(navArgument(Routes.ARG_POST_ID) { type = NavType.StringType }),
        ) { entry ->
            NewsDetailScreen(
                postId = entry.arguments?.getString(Routes.ARG_POST_ID).orEmpty(),
                onBack = { navController.popBackStack() },
            )
        }

        composable(Routes.WIKI) {
            WikiScreen(
                onBack = { navController.popBackStack() },
                onOpenNode = { nodeId -> navController.navigate(Routes.wikiPage(nodeId)) },
            )
        }

        composable(
            route = Routes.WIKI_PAGE,
            arguments = listOf(navArgument(Routes.ARG_NODE_ID) { type = NavType.StringType }),
        ) { entry ->
            WikiListScreen(
                nodeId = entry.arguments?.getString(Routes.ARG_NODE_ID).orEmpty(),
                onOpenEntry = { entryId -> navController.navigate(Routes.wikiEntry(entryId)) },
                onBack = { navController.popBackStack() },
            )
        }

        composable(
            route = Routes.WIKI_ENTRY,
            arguments = listOf(navArgument(Routes.ARG_ENTRY_ID) { type = NavType.StringType }),
        ) { entry ->
            WikiEntryScreen(
                entryId = entry.arguments?.getString(Routes.ARG_ENTRY_ID).orEmpty(),
                onBack = { navController.popBackStack() },
            )
        }

        composable(Routes.CALCULATOR) {
            CalculatorScreen(onBack = { navController.popBackStack() })
        }

        composable(Routes.RESOURCE) {
            ResourceBriefScreen(onBack = { navController.popBackStack() })
        }

        composable(Routes.REDEEM) {
            RedeemScreen(
                onBack = { navController.popBackStack() },
                onOpenNews = { navController.navigate(Routes.NEWS) },
            )
        }

        if (Flags.ECHO_ENGINE) {
            composable(Routes.ECHO_TOOL) {
                EchoToolScreen(onBack = { navController.popBackStack() })
            }
            composable(
                route = Routes.ECHO_TOOL_CHAR,
                arguments = listOf(navArgument(Routes.ARG_ECHO_CHAR) { type = NavType.StringType }),
            ) { entry ->
                EchoToolScreen(
                    onBack = { navController.popBackStack() },
                    charId = entry.arguments?.getString(Routes.ARG_ECHO_CHAR),
                )
            }
        }

        if (Flags.SCORE_ECHO) {
            composable(Routes.ECHO_SCORE) {
                EchoScoreScreen(onBack = { navController.popBackStack() })
            }
        }

        if (Flags.RANK) {
            composable(Routes.RANK) {
                RankHubScreen(
                    onBack = { navController.popBackStack() },
                    onOpenBoard = { board ->
                        navController.navigate(if (board == "one") Routes.RANK_ONE else Routes.rankBoard(board))
                    },
                    onOpenAuth = { navController.navigate(Routes.RANK_AUTH) },
                )
            }
            composable(
                route = Routes.RANK_BOARD,
                arguments = listOf(navArgument(Routes.ARG_BOARD) { type = NavType.StringType }),
            ) { entry ->
                RankBoardScreen(
                    boardId = entry.arguments?.getString(Routes.ARG_BOARD).orEmpty(),
                    onBack = { navController.popBackStack() },
                )
            }
            composable(Routes.RANK_ONE) {
                OneCharScreen(onBack = { navController.popBackStack() })
            }
            composable(Routes.RANK_AUTH) {
                RankAuthScreen(onBack = { navController.popBackStack() })
            }
        }
    }
}
