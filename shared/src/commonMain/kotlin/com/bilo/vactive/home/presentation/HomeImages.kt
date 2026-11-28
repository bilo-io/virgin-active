package com.bilo.vactive.home.presentation

import com.bilo.vactive.resources.Res
import com.bilo.vactive.resources.img_goal_classes
import com.bilo.vactive.resources.img_goal_explore
import com.bilo.vactive.resources.img_goal_spin
import com.bilo.vactive.resources.img_group_workout
import com.bilo.vactive.resources.img_hiit
import com.bilo.vactive.resources.img_pilates
import com.bilo.vactive.resources.img_placeholder
import com.bilo.vactive.resources.img_promo_summer_challenge
import com.bilo.vactive.resources.img_promo_welcome_bonus
import com.bilo.vactive.resources.img_reward_guest
import com.bilo.vactive.resources.img_reward_retail
import com.bilo.vactive.resources.img_reward_smoothie
import com.bilo.vactive.resources.img_spin
import com.bilo.vactive.resources.img_swimming
import com.bilo.vactive.resources.img_yoga
import org.jetbrains.compose.resources.DrawableResource

private val Images: Map<String, DrawableResource> =
    mapOf(
        "spin" to Res.drawable.img_spin,
        "yoga" to Res.drawable.img_yoga,
        "hiit" to Res.drawable.img_hiit,
        "groupWorkout" to Res.drawable.img_group_workout,
        "swimming" to Res.drawable.img_swimming,
        "pilates" to Res.drawable.img_pilates,
        "reward_smoothie" to Res.drawable.img_reward_smoothie,
        "reward_retail" to Res.drawable.img_reward_retail,
        "reward_guest" to Res.drawable.img_reward_guest,
        "goal_classes" to Res.drawable.img_goal_classes,
        "goal_spin" to Res.drawable.img_goal_spin,
        "goal_explore" to Res.drawable.img_goal_explore,
        "promo_summer_challenge" to Res.drawable.img_promo_summer_challenge,
        "promo_welcome_bonus" to Res.drawable.img_promo_welcome_bonus,
    )

/** Maps the manifest's `imageRef` asset key to a bundled generic icon; anything unknown or missing is a placeholder. */
internal fun imageResFor(imageRef: String?): DrawableResource = Images[imageRef] ?: Res.drawable.img_placeholder
