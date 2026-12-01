package com.carrot123.until_eternity.client.entity;

import com.carrot123.until_eternity.UntilEternity;
import com.carrot123.until_eternity.entity.OcureamEntity;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import software.bernie.geckolib.constant.DataTickets;
import software.bernie.geckolib.core.animation.AnimationState;
import software.bernie.geckolib.model.DefaultedEntityGeoModel;

public class OcureamModel extends DefaultedEntityGeoModel<OcureamEntity> {
    public OcureamModel() {
        super(ResourceLocation.fromNamespaceAndPath(UntilEternity.MODID, "ocuream"));
    }

    @Override
    public void setCustomAnimations(OcureamEntity entity, long instanceId, AnimationState<OcureamEntity> state) {
        // Only skip while an attack is actively playing. The attack animation holds its last frame
        // afterwards (thenPlayAndHold); resetting it at the end caused animation bugs.
        if (entity.isDying() || entity.isAttackAnimating()) {
            return;
        }

        var view = state.getData(DataTickets.ENTITY_MODEL_DATA);
        if (view != null) {
            getBone("HEAD").ifPresent(head -> {
                var pose = head.getInitialSnapshot();
                head.setRotX(pose.getRotX() + Mth.clamp(view.headPitch(), -50.0F, 50.0F) * Mth.DEG_TO_RAD);
                head.setRotY(pose.getRotY() + Mth.clamp(view.netHeadYaw(), -60.0F, 60.0F) * Mth.DEG_TO_RAD);
            });
        }

        // Same stride curve the vanilla player model uses: the legs counter-swing at the hips.
        float stride = Mth.cos(state.getLimbSwing() * 0.6662F)
                * Mth.clamp(state.getLimbSwingAmount(), 0.0F, 1.0F);
        setSwing("LEG_L", stride * 1.4F);
        setSwing("LEG_R", -stride * 1.4F);
        setSwing("ARM_L", stride * 0.35F);
        setSwing("ARM_R", stride * 0.35F);
    }

    private void setSwing(String name, float offset) {
        getBone(name).ifPresent(bone -> bone.setRotX(bone.getInitialSnapshot().getRotX() + offset));
    }
}
