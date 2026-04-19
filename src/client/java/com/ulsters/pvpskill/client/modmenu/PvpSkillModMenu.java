package com.ulsters.pvpskill.client.modmenu;

import com.terraformersmc.modmenu.api.ConfigScreenFactory;
import com.terraformersmc.modmenu.api.ModMenuApi;
import com.ulsters.pvpskill.client.screen.PvpSkillConfigScreen;

public final class PvpSkillModMenu implements ModMenuApi {
	@Override
	public ConfigScreenFactory<?> getModConfigScreenFactory() {
		return PvpSkillConfigScreen::new;
	}
}
