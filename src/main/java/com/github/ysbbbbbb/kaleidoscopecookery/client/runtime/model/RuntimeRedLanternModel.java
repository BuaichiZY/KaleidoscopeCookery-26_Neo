package com.github.ysbbbbbb.kaleidoscopecookery.client.runtime.model;

import net.minecraft.client.model.Model;
import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeDeformation;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.model.geom.builders.PartDefinition;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.resources.Identifier;
import net.minecraft.util.Unit;

public final class RuntimeRedLanternModel extends Model<Unit> {
   public static final ModelLayerLocation LAYER_LOCATION = new ModelLayerLocation(
      Identifier.fromNamespaceAndPath("kaleidoscope_cookery", "red_lantern"), "main"
   );

   public RuntimeRedLanternModel(ModelPart root) {
      super(root, RenderTypes::entityCutout);
   }

   public static LayerDefinition createBodyLayer() {
      MeshDefinition meshdefinition = new MeshDefinition();
      PartDefinition partdefinition = meshdefinition.getRoot();

      PartDefinition bone = partdefinition.addOrReplaceChild(
         "bone",
         CubeListBuilder.create()
            .texOffs(40, 22).addBox(-11.0F, -3.0F, 5.0F, 6.0F, 1.0F, 6.0F, new CubeDeformation(0.0F))
            .texOffs(27, 29).addBox(-10.5F, -3.0F, 5.5F, 5.0F, 4.0F, 5.0F, new CubeDeformation(0.0F))
            .texOffs(16, 43).addBox(-14.0F, -12.0F, 2.0F, 12.0F, 9.0F, 12.0F, new CubeDeformation(0.0F))
            .texOffs(48, 31).addBox(-10.0F, -14.0F, 6.0F, 4.0F, 2.0F, 4.0F, new CubeDeformation(0.0F)),
         PartPose.offset(8.0F, 24.0F, -8.0F)
      );

      bone.addOrReplaceChild(
         "bone_r1",
         CubeListBuilder.create()
            .texOffs(0, 0).addBox(-1.5F, -2.5F, 0.0F, 0.0F, 5.0F, 0.0F, new CubeDeformation(0.0F))
            .texOffs(58, 0).addBox(-1.5F, -0.5F, 0.0F, 3.0F, 3.0F, 0.0F, new CubeDeformation(0.0F))
            .texOffs(58, -3).addBox(0.0F, -0.5F, -1.5F, 0.0F, 3.0F, 3.0F, new CubeDeformation(0.0F)),
         PartPose.offsetAndRotation(-8.0F, -15.5F, 8.0F, 0.0F, 0.7854F, 0.0F)
      );

      return LayerDefinition.create(meshdefinition, 64, 64);
   }
}
