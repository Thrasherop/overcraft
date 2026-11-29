package dev.overcraft.client.effect;

/**
 * Moira's palettes' stops (EffectArt.Palette.MOIRA_*), apart from HeroPalettes as WidowmakerPalettes are. Each is (mask value, r, g, b)
 * stops, linear, black at 0, read from her effects' colour LUTs (tools/reference/moira-effects.md "Palettes", from fx_moira_pal.py:
 * HDR rows hue-clamped, a near-white top dropped so a solid mask ends on the colour, falling rows reversed). "XXXX rN" is the LUT and its
 * row. Twins: hers gold (heal) / purple (damage), as her enemies see them orange / red (M). Ours, marked: three rows that fall to black
 * or blue at their top (FADE_FLASH, FADE_END_FLASH, FADE_STREAK) are reversed by hand.
 */
final class MoiraPalettes {
	private MoiraPalettes() {
	}

	/** 2A24 r4: spray puffs 1DFCA x 1DFCB x 2C98D, 0.4-0.6 m, 35 m/s, 0.425 s (1F0E C75). */
	static final float[] SPRAY = {0,0,0,0, .25f,1,.521f,.008f, .5f,1,.521f,.008f, .75f,1,.773f,.036f, 1,1,.93f,.474f};

	/** 2571 r4: its twin (1F0E C79). */
	static final float[] SPRAY_ENEMY = {0,0,0,0, .25f,1,.176f,.093f, .5f,1,.387f,.155f, .75f,1,.687f,.286f, 1,1,.708f,.296f};

	/** EE1C r5: spray ribbon 1038 x 1344, 0.25 m, 40 m/s, 0.25 s (1F0E C82). */
	static final float[] SPRAY_RIBBON = {0,0,0,0, .25f,1,.634f,0, .5f,1,.735f,0, .75f,1,.806f,0, 1,1,.974f,.402f};

	/** DBD3 r5: its twin (1F0E C88). */
	static final float[] SPRAY_RIBBON_ENEMY = {0,0,0,0, .25f,.673f,.145f,.015f, .5f,.931f,.304f,.032f, .75f,1,.408f,.042f, 1,1,.462f,.048f};

	/** AAC7 r3: spray streaks 1DFCA x 1DFCB x 2C98D 1 +- 0.5 m, stretch 1.5, 5-10 m/s, 0.1-0.15 s (1F0E C61). */
	static final float[] SPRAY_STREAK = {0,0,0,0, .25f,1,.673f,.093f, .5f,1,.759f,.155f, .75f,1,.843f,.286f, 1,1,.846f,.296f};

	/** 2A15 r1: spray hit sparks 1F35, 0.15-0.3 m, 3-4 m/s, 0.1-0.5 s (1F43 C5). */
	static final float[] SPRAY_HIT = {0,0,0,0, .25f,.499f,.426f,.005f, .5f,.565f,.483f,.006f, .75f,.737f,.63f,.008f, 1,1,.947f,.434f};

	/** B498 r2: heal-over-time halo 52E8 2 m, 0.6 s, 3 /s (2074 C10). */
	static final float[] HOT = {0,0,0,0, .25f,1,1,.004f, .5f,1,1,.004f, .75f,1,1,.004f, 1,1,1,.004f};

	/** 186B r5: beam ribbons 12201 x 19167, 0.5 / 0.75 m (1F31 C58 / C60 / C62). */
	static final float[] BEAM = {0,0,0,0, .25f,.012f,.001f,.021f, .5f,.352f,.007f,1, .75f,.698f,.012f,1, 1,.887f,.059f,1};

	/** 01FA r4: beam strands 12201 x 19167, 0.06 / 0.04 / 0.02 m (1F31 C65 / C67 / C69). */
	static final float[] BEAM_THIN = {0,0,0,0, .25f,.012f,.001f,.021f, .5f,.352f,.007f,1, .75f,.698f,.012f,1, 1,.887f,.059f,1};

	/** E016 r4: their twin; the only beam its target sees (1F31 C72-C76, 2061 C10-C14). */
	static final float[] BEAM_THIN_ENEMY = {0,0,0,0, .25f,.013f,.001f,.001f, .5f,1,.036f,.011f, .75f,1,.036f,.011f, 1,1,.283f,.009f};

	/** B409 r7: hand wisps on meshes F146 / F147, 0.2 +- 0.05 / 0.5 +- 0.25 m (1F12 C32-C39). */
	static final float[] BEAM_HAND = {0,0,0,0, .25f,.003f,0,.006f, .5f,.051f,.003f,.149f, .75f,.319f,.009f,1, 1,.799f,.087f,1};

	/** 3981 r7: their twin (1F12 C42 / C44). */
	static final float[] BEAM_HAND_ENEMY = {0,0,0,0, .25f,.014f,.001f,.001f, .5f,.056f,.004f,.004f, .75f,1,.053f,.039f, 1,1,.761f,.611f};

	/** D86E r7: wisps on the target, meshes F157 / F158 1 m, 0.2-1 s (1F31 C40-C46). */
	static final float[] BEAM_TARGET = {0,0,0,0, .25f,.177f,.005f,.553f, .5f,.321f,.009f,1, .75f,.604f,.055f,1, 1,.799f,.087f,1};

	/** 2F02 r8: their twin (1F31 C48-C54). */
	static final float[] BEAM_TARGET_ENEMY = {0,0,0,0, .25f,0,0,0, .5f,0,0,0, .75f,.259f,.019f,.015f, 1,.828f,.062f,.049f};

	/** 18F8 r0: beam end flash CAE 0.32-0.79 m, 0.11-0.23 s (208E C7). */
	static final float[] BEAM_END = {0,0,0,0, .25f,.352f,.113f,0, .5f,.545f,.226f,0, .75f,.735f,.336f,0, 1,.921f,.446f,0};

	/** DE13 r8: heal orb shell 507F 0.5 (1F8E C35). */
	static final float[] ORB_HEAL = {0,0,0,0, .25f,.334f,.158f,0, .5f,.598f,.263f,0, .75f,.799f,.571f,.016f, 1,1,.879f,.032f};

	/** D5E0 r8: its twin (1F8E C37). */
	static final float[] ORB_HEAL_ENEMY = {0,0,0,0, .25f,.725f,.159f,.001f, .5f,1,.247f,.002f, .75f,1,.425f,.074f, 1,1,.604f,.147f};

	/** B9F9 r2: heal orb core 507F 0.3 (1F8E C39). */
	static final float[] ORB_HEAL_CORE = {0,0,0,0, .25f,1,.947f,.095f, .5f,1,.824f,.045f, .75f,1,.76f,.084f, 1,1,.879f,.314f};

	/** 84B7 r2: its twin (1F8E C41). */
	static final float[] ORB_HEAL_CORE_ENEMY = {0,0,0,0, .25f,1,.095f,.095f, .5f,1,.153f,.044f, .75f,1,.309f,.036f, 1,1,.597f,.136f};

	/** 5509 r4: heal orb glow DBF 1.75 (1F8E C51). */
	static final float[] ORB_HEAL_GLOW = {0,0,0,0, .25f,1,.976f,.016f, .5f,.98f,1,.021f, .75f,1,.976f,.015f, 1,1,.932f,.009f};

	/** F48E r4: its twin (1F8E C59). */
	static final float[] ORB_HEAL_GLOW_ENEMY = {0,0,0,0, .25f,1,.161f,.02f, .5f,1,.23f,.03f, .75f,1,.162f,.021f, 1,1,.078f,.009f};

	/** C935 r8: damage orb shell 507F 0.5 (1F7C C33). */
	static final float[] ORB_DMG = {0,0,0,0, .25f,.129f,.006f,.278f, .5f,.25f,.012f,.534f, .75f,.194f,.018f,.767f, 1,.138f,.024f,1};

	/** DF5D r8: its twin (1F7C C31). */
	static final float[] ORB_DMG_ENEMY = {0,0,0,0, .25f,.254f,.006f,.019f, .5f,.5f,.012f,.021f, .75f,.75f,.018f,.022f, 1,1,.024f,.024f};

	/** 39DA r2: damage orb core 507F 0.3 (1F7C C37). */
	static final float[] ORB_DMG_CORE = {0,0,0,0, .25f,.33f,.043f,1, .5f,.035f,.007f,.152f, .75f,.623f,.044f,1, 1,.59f,.078f,1};

	/** 9829 r2: its twin (1F7C C35). */
	static final float[] ORB_DMG_CORE_ENEMY = {0,0,0,0, .25f,1,.043f,.043f, .5f,.152f,.007f,.007f, .75f,1,.117f,.117f, 1,1,.12f,.12f};

	/** 4B89 r4: damage orb glow DBF 1.75, the red row (1F7C C52; its twin C57 9FC0 has no colour row). */
	static final float[] ORB_DMG_GLOW_ENEMY = {0,0,0,0, .25f,1,.034f,.034f, .5f,1,.061f,.061f, .75f,1,.035f,.035f, 1,1,.009f,.009f};

	/** FCAF r1: damage orb streaks 1F35 0.25-0.5 m, stretch 8, 1-2 m/s, 1-2.5 s (1F7C C60). */
	static final float[] ORB_DMG_STREAK = {0,0,0,0, .25f,.062f,.009f,.158f, .5f,.107f,.014f,.262f, .75f,.15f,.02f,.362f, 1,.418f,.055f,1};

	/** 8195 r1: its twin (1F7C C50). */
	static final float[] ORB_DMG_STREAK_ENEMY = {0,0,0,0, .25f,.158f,.009f,.009f, .5f,.262f,.014f,.014f, .75f,.362f,.02f,.02f, 1,1,.055f,.055f};

	/** 2C94 r4: heal tendril 12201 x 19167, 0.2 m (1F8F C7). */
	static final float[] TENDRIL_HEAL = {0,0,0,0, .25f,1,.521f,.008f, .5f,1,.521f,.008f, .75f,1,.803f,.039f, 1,1,.914f,.361f};

	/** 320E r4: its twin (1F8F C9). */
	static final float[] TENDRIL_HEAL_ENEMY = {0,0,0,0, .25f,1,.139f,.008f, .5f,1,.186f,.015f, .75f,1,.34f,.039f, 1,1,.738f,.361f};

	/** 4C6E r4: damage tendril 12201 x 19167, 0.4 m (1F7D C7). */
	static final float[] TENDRIL_DMG = {0,0,0,0, .25f,.014f,.001f,.025f, .5f,.352f,.007f,1, .75f,.619f,.011f,1, 1,.913f,.165f,1};

	/** CF5B r4: its twin (1F7D C9). */
	static final float[] TENDRIL_DMG_ENEMY = {0,0,0,0, .25f,.021f,.001f,.001f, .5f,1,.038f,.007f, .75f,1,.113f,.011f, 1,1,.468f,.165f};

	/** FE8D r4: heal orb's end: hemisphere 963D 4-5 m, 0.4 s (5FB5 C17). */
	static final float[] ORB_END_HEAL = {0,0,0,0, .25f,.96f,.715f,0, .5f,1,.869f,.234f, .75f,1,.959f,.499f, 1,1,.991f,.776f};

	/** 0EDB r1: its 20 sparks 1F35 at 5 m/s, stretch 7 (5FB5 C15). */
	static final float[] ORB_END_HEAL_SPARK = {0,0,0,0, .25f,.41f,.379f,.005f, .5f,.402f,.372f,.008f, .75f,.431f,.408f,.081f, 1,1,.965f,.333f};

	/** 3DC2 r4: damage orb's end: hemisphere 963D 4-5 m, 0.4 s (5FFD C17). */
	static final float[] ORB_END_DMG = {0,0,0,0, .25f,.062f,0,.171f, .5f,.142f,0,.319f, .75f,.249f,.001f,.503f, 1,.008f,0,.497f};

	/** 60BA r1: its sparks (5FFD C15). */
	static final float[] ORB_END_DMG_SPARK = {0,0,0,0, .25f,.151f,.011f,.378f, .5f,.19f,.008f,.406f, .75f,.227f,.005f,.433f, 1,.572f,.005f,1};

	/** DDAD r7: Fade smoke 1001B x 10CA7 x 16E9D, 5 m, 0.385 s (1F19 C30; C34 / C38 / C42 the same row). */
	static final float[] FADE_SMOKE = {0,0,0,0, .25f,.004f,.002f,.006f, .5f,.004f,.002f,.006f, .75f,.004f,.002f,.006f, 1,.142f,.036f,.542f};

	/** F7C1 r7: its twin (1F19 C28). */
	static final float[] FADE_SMOKE_ENEMY = {0,0,0,0, .25f,.006f,.002f,.002f, .5f,.006f,.002f,.002f, .75f,.006f,.002f,.002f, 1,.542f,.036f,.036f};

	/** 5079 r1, reversed by hand (ours): Fade flash FFC0 x 10009 x 4DB x 1001B, 2.5 +- 1 m, 0.4-0.65 s (1F19 C44). */
	static final float[] FADE_FLASH = {0,0,0,0, .33f,.105f,.013f,1, .67f,.311f,.055f,1, 1,.785f,.188f,1};

	/** E0E7 r0: Fade's 25 sparks 1F35 drawn in at 7-12 m/s, 0.15 +- 0.1 m (1F19 C46). */
	static final float[] FADE_SPARK = {0,0,0,0, .25f,1,.117f,.015f, .5f,1,.069f,.018f, .75f,1,.031f,.02f, 1,1,0,.022f};

	/** 6466 r1, reversed by hand (ours): Fade end's 40 streaks 1F35 at 5-12 m/s, 0.25-0.35 m, stretch 8, 1-2.5 s (1F1A C20). */
	static final float[] FADE_STREAK = {0,0,0,0, .33f,.134f,.168f,.244f, .67f,.265f,.321f,.456f, 1,.372f,.319f,.602f};

	/** 2243 r1, reversed by hand (ours): Fade end's flash 1.5 +- 0.75 m, 1-1.25 s (1F1A C32). */
	static final float[] FADE_END_FLASH = {0,0,0,0, .33f,.445f,.079f,1, .67f,.943f,.305f,1, 1,1,.476f,.329f};

	/** D012 r5: the beam's gold ribbon 16E9D x C495, 1.5 m (1F09 C102; C106 B855 r5 1.2 m, C89 0F01 r5 0.6 m alike). */
	static final float[] COAL_GOLD = {0,0,0,0, .25f,1,.524f,.008f, .5f,1,.653f,.022f, .75f,1,.798f,.038f, 1,1,.913f,.361f};

	/** C915 r5: its twin 1.2 m (1F09 C104). */
	static final float[] COAL_GOLD_ENEMY = {0,0,0,0, .25f,1,.042f,.008f, .5f,1,.15f,.022f, .75f,1,.271f,.038f, 1,1,.913f,.361f};

	/** CF0C r5: the beam's purple ribbon 127C6 x 19167, 1.0 m (1F09 C111; C65 65C5 r5 0.6 m on 99F 16E9D x 2C857). */
	static final float[] COAL_PURPLE = {0,0,0,0, .25f,.354f,.007f,1, .5f,.352f,.007f,1, .75f,.882f,.05f,1, 1,.913f,.153f,1};

	/** A304 r5: its twin 0.8 m (1F09 C113). */
	static final float[] COAL_PURPLE_ENEMY = {0,0,0,0, .25f,1,.038f,.007f, .5f,1,.073f,.009f, .75f,1,.178f,.015f, 1,1,.456f,.153f};

	/** B3F2 r8: the hand's wisps F1B6, 10 /s (1F09 C61). */
	static final float[] COAL_HAND = {0,0,0,0, .25f,.001f,0,.001f, .5f,.08f,.002f,.251f, .75f,.6f,.054f,1, 1,.799f,.086f,1};

	/** 813C r6: the hand's glow 12A1D x 12737 on 566F x15 = 0.84 m, 2 s (1F09 C122). */
	static final float[] COAL_GLOW = {0,0,0,0, .25f,1,.644f,0, .5f,1,.644f,0, .75f,1,.644f,0, 1,1,.897f,.402f};
}

