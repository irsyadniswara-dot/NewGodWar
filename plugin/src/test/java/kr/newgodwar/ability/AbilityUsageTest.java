package kr.newgodwar.ability;

import kr.newgodwar.ability.api.AbilityDefinition;
import kr.newgodwar.ability.builtin.DefaultAbilityRegistrar;
import org.junit.Test;
import static org.junit.Assert.*;

public final class AbilityUsageTest {
    @Test
    public void everyBuiltinActiveSkillExplainsHowToTriggerIt() {
        AbilityRegistry registry = new AbilityRegistry();
        new DefaultAbilityRegistrar().registerAbilities(registry);
        assertTrue(registry.all().size() > 80);
        for (AbilityDefinition ability : registry.all()) {
            checkUsage(ability.id(), ability.normalSkill());
            checkUsage(ability.id(), ability.advancedSkill());
        }
        AbilityDefinition voodoo = registry.get("voodoo");
        assertTrue(voodoo.normalSkill().contains("klik kiri papan"));
        assertTrue(voodoo.passiveSkill().contains("7 detik"));
        assertTrue(registry.get("counter").normalSkill().contains("/x <pemain>"));
        assertTrue(registry.get("hecate").advancedSkill().contains("/x <pemain>"));
    }

    @Test
    public void onlyTargetAbilitiesMentionTheTargetCommand() {
        AbilityRegistry registry = new AbilityRegistry();
        new DefaultAbilityRegistrar().registerAbilities(registry);
        for (AbilityDefinition ability : registry.all()) {
            boolean mentionsTarget = (ability.normalSkill() + ability.advancedSkill() + ability.passiveSkill()).contains("/x");
            assertEquals(ability.id() + ": /x guidance must match requiresTarget()",
                ability.create().requiresTarget(), mentionsTarget);
        }
    }

    private void checkUsage(String id, String skill) {
        if (skill.isEmpty() || "tiada".equals(skill)) return;
        assertTrue(id + ": missing input instructions: " + skill,
            skill.contains("klik") || skill.contains("chat"));
    }
}
