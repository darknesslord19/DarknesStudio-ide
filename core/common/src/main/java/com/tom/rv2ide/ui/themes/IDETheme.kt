/*
 *  This file is part of AndroidIDE.
 *
 *  AndroidIDE is free software: you can redistribute it and/or modify
 *  it under the terms of the GNU General Public License as published by
 *  the Free Software Foundation, either version 3 of the License, or
 *  (at your option) any later version.
 *
 *  AndroidIDE is distributed in the hope that it will be useful,
 *  but WITHOUT ANY WARRANTY; without even the implied warranty of
 *  MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE.  See the
 *  GNU General Public License for more details.
 *
 *  You should have received a copy of the GNU General Public License
 *   along with AndroidIDE.  If not, see <https://www.gnu.org/licenses/>.
 */

package com.tom.rv2ide.ui.themes

import androidx.annotation.StringRes
import androidx.annotation.StyleRes
import com.tom.rv2ide.resources.R

/**
 * Themes in AndroidIDE.
 *
 * @author Akash Yadav
 */
enum class IDETheme(
    @StyleRes val styleLight: Int,
    @StyleRes val styleDark: Int,
    @StringRes val title: Int,
) {

  /** Blue Wave theme. */
  BLUE_WAVE(
      R.style.Theme_AndroidIDE_BlueWave,
      R.style.Theme_AndroidIDE_BlueWave_Dark,
      R.string.theme_blue_wave,
  ),

  /** Sunny Glow theme. */
  SUNNY_GLOW(
      R.style.Theme_AndroidIDE_SunnyGlow,
      R.style.Theme_AndroidIDE_SunnyGlow_Dark,
      R.string.theme_sunny_glow,
  ),

  /** Greenish theme. */
  GREENISH(
      R.style.Theme_AndroidIDE_Greenish,
      R.style.Theme_AndroidIDE_Greenish_Dark,
      R.string.theme_greenish,
  ),

  /** VSCode theme. */
  VSCODE(
      R.style.Theme_AndroidIDE_VSCode,
      R.style.Theme_AndroidIDE_VSCode_Dark,
      R.string.theme_vscode,
  ),

  /** Charcoal (koyu). */
  PACK_CHARCOAL(
      R.style.Theme_AndroidIDE_Pack_Charcoal,
      R.style.Theme_AndroidIDE_Pack_Charcoal,
      R.string.theme_pack_charcoal,
  ),

  /** Anthracite (koyu). */
  PACK_ANTHRACITE(
      R.style.Theme_AndroidIDE_Pack_Anthracite,
      R.style.Theme_AndroidIDE_Pack_Anthracite,
      R.string.theme_pack_anthracite,
  ),

  /** Midnight (koyu). */
  PACK_MIDNIGHT(
      R.style.Theme_AndroidIDE_Pack_Midnight,
      R.style.Theme_AndroidIDE_Pack_Midnight,
      R.string.theme_pack_midnight,
  ),

  /** Obsidian (koyu). */
  PACK_OBSIDIAN(
      R.style.Theme_AndroidIDE_Pack_Obsidian,
      R.style.Theme_AndroidIDE_Pack_Obsidian,
      R.string.theme_pack_obsidian,
  ),

  /** Ember (koyu). */
  PACK_EMBER(
      R.style.Theme_AndroidIDE_Pack_Ember,
      R.style.Theme_AndroidIDE_Pack_Ember,
      R.string.theme_pack_ember,
  ),

  /** Forest Night (koyu). */
  PACK_FOREST(
      R.style.Theme_AndroidIDE_Pack_Forest,
      R.style.Theme_AndroidIDE_Pack_Forest,
      R.string.theme_pack_forest,
  ),

  /** Deep Ocean (koyu). */
  PACK_OCEAN(
      R.style.Theme_AndroidIDE_Pack_Ocean,
      R.style.Theme_AndroidIDE_Pack_Ocean,
      R.string.theme_pack_ocean,
  ),

  /** Rose Coal (koyu). */
  PACK_ROSE(
      R.style.Theme_AndroidIDE_Pack_Rose,
      R.style.Theme_AndroidIDE_Pack_Rose,
      R.string.theme_pack_rose,
  ),

  /** Gold Coal (koyu). */
  PACK_GOLD(
      R.style.Theme_AndroidIDE_Pack_Gold,
      R.style.Theme_AndroidIDE_Pack_Gold,
      R.string.theme_pack_gold,
  ),

  /** Violet Night (koyu). */
  PACK_VIOLET(
      R.style.Theme_AndroidIDE_Pack_Violet,
      R.style.Theme_AndroidIDE_Pack_Violet,
      R.string.theme_pack_violet,
  ),

  /** Nord (koyu). */
  PACK_NORD(
      R.style.Theme_AndroidIDE_Pack_Nord,
      R.style.Theme_AndroidIDE_Pack_Nord,
      R.string.theme_pack_nord,
  ),

  /** Dracula (koyu). */
  PACK_DRACULA(
      R.style.Theme_AndroidIDE_Pack_Dracula,
      R.style.Theme_AndroidIDE_Pack_Dracula,
      R.string.theme_pack_dracula,
  ),

  /** Monokai (koyu). */
  PACK_MONOKAI(
      R.style.Theme_AndroidIDE_Pack_Monokai,
      R.style.Theme_AndroidIDE_Pack_Monokai,
      R.string.theme_pack_monokai,
  ),

  /** Solar Dark (koyu). */
  PACK_SOLAR(
      R.style.Theme_AndroidIDE_Pack_Solar,
      R.style.Theme_AndroidIDE_Pack_Solar,
      R.string.theme_pack_solar,
  ),

  /** Gruvbox (koyu). */
  PACK_GRUVBOX(
      R.style.Theme_AndroidIDE_Pack_Gruvbox,
      R.style.Theme_AndroidIDE_Pack_Gruvbox,
      R.string.theme_pack_gruvbox,
  ),

  /** Tokyo Night (koyu). */
  PACK_TOKYO(
      R.style.Theme_AndroidIDE_Pack_Tokyo,
      R.style.Theme_AndroidIDE_Pack_Tokyo,
      R.string.theme_pack_tokyo,
  ),

  /** One Dark (koyu). */
  PACK_ONEDARK(
      R.style.Theme_AndroidIDE_Pack_Onedark,
      R.style.Theme_AndroidIDE_Pack_Onedark,
      R.string.theme_pack_onedark,
  ),

  /** Mocha (koyu). */
  PACK_MOCHA(
      R.style.Theme_AndroidIDE_Pack_Mocha,
      R.style.Theme_AndroidIDE_Pack_Mocha,
      R.string.theme_pack_mocha,
  ),

  /** AMOLED Black (koyu). */
  PACK_AMOLED(
      R.style.Theme_AndroidIDE_Pack_Amoled,
      R.style.Theme_AndroidIDE_Pack_Amoled,
      R.string.theme_pack_amoled,
  ),

  /** Crimson Night (koyu). */
  PACK_CRIMSON(
      R.style.Theme_AndroidIDE_Pack_Crimson,
      R.style.Theme_AndroidIDE_Pack_Crimson,
      R.string.theme_pack_crimson,
  ),

  /** Material You theme. */
  MATERIAL_YOU(-1, -1, R.string.theme_material_you);

  companion object {

    /** The default theme. */
    val DEFAULT = SUNNY_GLOW

    /** Preserve unknown preference values for downgrades while using a safe local default. */
    @JvmStatic
    fun fromStoredName(name: String?): IDETheme =
        entries.firstOrNull { it.name == name } ?: DEFAULT
  }
}
