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

/** Maps the manifest's `imageRef` asset key to a bundled generic icon; anything unknown or missing is a placeholder. */
internal fun imageResFor(imageRef: String?): DrawableResource =
    when (imageRef) {
        "spin" -> Res.drawable.img_spin
        "yoga" -> Res.drawable.img_yoga
        "hiit" -> Res.drawable.img_hiit
        "groupWorkout" -> Res.drawable.img_group_workout
        "swimming" -> Res.drawable.img_swimming
        "pilates" -> Res.drawable.img_pilates
        "reward_smoothie" -> Res.drawable.img_reward_smoothie
        "reward_retail" -> Res.drawable.img_reward_retail
        "reward_guest" -> Res.drawable.img_reward_guest
        "goal_classes" -> Res.drawable.img_goal_classes
        "goal_spin" -> Res.drawable.img_goal_spin
        "goal_explore" -> Res.drawable.img_goal_explore
        "promo_summer_challenge" -> Res.drawable.img_promo_summer_challenge
        "promo_welcome_bonus" -> Res.drawable.img_promo_welcome_bonus
        else -> Res.drawable.img_placeholder
    }
