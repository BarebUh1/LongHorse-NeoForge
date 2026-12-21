package ru.longhorse.mod.client;

import net.minecraft.client.model.HierarchicalModel;
import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeDeformation;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.model.geom.builders.PartDefinition;
import net.minecraft.resources.ResourceLocation;
import ru.longhorse.mod.LongHorseEntity;

public class LongHorseModel extends HierarchicalModel<LongHorseEntity> {
    public static final ModelLayerLocation LAYER = new ModelLayerLocation(
            ResourceLocation.fromNamespaceAndPath("longhorse", "long_horse"), "main");
    private static final int SEGMENTS = 280;
    private static final int[] RUN_STARTS = {0,14,28,44,60,78,96,116,136,158,180,204,228,254};
    private static final float[] TAPER = {1.00F,0.96F,0.89F,0.80F,0.69F,0.57F,0.44F,0.32F,0.21F,0.12F,0.05F,0.0F};

    private final ModelPart rootPart, head, jaw;
    private final ModelPart[] neck = new ModelPart[SEGMENTS];

    public LongHorseModel(ModelPart root) {
        rootPart = root;
        head = root.getChild("head");
        jaw = head.getChild("lower_jaw");
        neck[0] = head.getChild("neck_000");
        for (int i = 1; i < neck.length; i++) neck[i] = neck[i - 1].getChild(String.format("neck_%03d", i));
    }

    @Override public ModelPart root() { return rootPart; }

    private static float turnForRun(int run) {
        return switch (run % 4) {
            case 1, 2 -> (float)(Math.PI / 2.0D);
            default -> (float)(-Math.PI / 2.0D);
        };
    }

    public static LayerDefinition createBodyLayer() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition root = mesh.getRoot();

        // Rounded skull, elongated nasal bridge, tapered muzzle and cheek plates.
        PartDefinition head = root.addOrReplaceChild("head", CubeListBuilder.create()
                .texOffs(0,18).addBox(-3.9F,-3.8F,-4.4F,7.8F,7.4F,8.2F,new CubeDeformation(0.35F))
                .texOffs(34,18).addBox(-2.2F,-1.6F,-13.1F,4.4F,3.25F,10.2F,new CubeDeformation(0.16F))
                .texOffs(68,18).addBox(-1.85F,-1.1F,-16.3F,3.7F,2.5F,4.0F,new CubeDeformation(0.10F))
                .texOffs(0,48).addBox(-1.35F,-0.75F,-18.4F,2.7F,1.85F,2.6F,new CubeDeformation(0.08F))
                .texOffs(20,36).addBox(-1.25F,-2.05F,-12.7F,2.5F,0.85F,8.4F)
                .texOffs(40,36).addBox(-4.85F,-0.35F,-5.2F,1.9F,3.0F,7.2F,new CubeDeformation(0.22F))
                .texOffs(40,36).addBox(2.95F,-0.35F,-5.2F,1.9F,3.0F,7.2F,new CubeDeformation(0.22F))
                .texOffs(20,48).addBox(-4.65F,-4.55F,-4.5F,2.3F,1.75F,7.7F,new CubeDeformation(0.12F))
                .texOffs(20,48).addBox(2.35F,-4.55F,-4.5F,2.3F,1.75F,7.7F,new CubeDeformation(0.12F)),
                PartPose.ZERO);

        head.addOrReplaceChild("left_socket",CubeListBuilder.create().texOffs(0,36)
                .addBox(-1.1F,-1.6F,-2.05F,2.2F,3.2F,4.1F),PartPose.offset(-4.0F,-1.05F,-2.45F));
        head.addOrReplaceChild("right_socket",CubeListBuilder.create().texOffs(0,36)
                .addBox(-1.1F,-1.6F,-2.05F,2.2F,3.2F,4.1F),PartPose.offset(4.0F,-1.05F,-2.45F));
        head.addOrReplaceChild("left_nostril",CubeListBuilder.create().texOffs(0,48)
                .addBox(-0.42F,-0.3F,-0.12F,0.84F,0.6F,0.3F),PartPose.offset(-1.05F,0.2F,-18.25F));
        head.addOrReplaceChild("right_nostril",CubeListBuilder.create().texOffs(0,48)
                .addBox(-0.42F,-0.3F,-0.12F,0.84F,0.6F,0.3F),PartPose.offset(1.05F,0.2F,-18.25F));

        PartDefinition jaw = head.addOrReplaceChild("lower_jaw",CubeListBuilder.create()
                .texOffs(68,18).addBox(-2.25F,0.0F,-8.7F,4.5F,1.65F,11.5F,new CubeDeformation(0.12F))
                .texOffs(84,36).addBox(-1.55F,0.65F,-9.0F,3.1F,0.85F,2.2F),
                PartPose.offset(0.0F,1.55F,-7.2F));
        CubeListBuilder teeth = CubeListBuilder.create();
        float[] tx={-1.65F,-0.56F,0.56F,1.65F}, tz={-7.6F,-5.0F,-2.8F,-7.6F};
        for(int i=0;i<tx.length;i++) teeth.texOffs(14,36).addBox(tx[i]-0.34F,1.05F,tz[i],0.68F,i==1||i==2?1.45F:1.15F,0.82F);
        jaw.addOrReplaceChild("teeth",teeth,PartPose.ZERO);

        PartDefinition parent=head;
        for(int i=0;i<SEGMENTS;i++){
            float p=i/(float)(SEGMENTS-1);
            float w=5.9F-p*0.85F+(float)Math.sin(i*0.23F)*0.13F;
            float d=5.65F-p*0.72F+(float)Math.sin(i*0.19F+0.7F)*0.11F;
            int u=i<2?32:((i/24)%3==0?0:((i/24)%3==1?64:96));
            CubeListBuilder section=CubeListBuilder.create().texOffs(u,0)
                .addBox(-w/2,-8.78F,-d/2,w,10.45F,d,new CubeDeformation(0.28F))
                .texOffs(84,36).addBox(-0.95F,-8.35F,-d/2-0.18F,1.9F,9.5F,0.42F,new CubeDeformation(0.12F));
            PartPose pivot=i==0?PartPose.offset(0,0,3.25F):PartPose.offset(0,-7.1F,0);
            parent=parent.addOrReplaceChild(String.format("neck_%03d",i),section,pivot);
        }
        return LayerDefinition.create(mesh,128,128);
    }

    @Override public void setupAnim(LongHorseEntity entity,float limbSwing,float limbSwingAmount,
                                    float ageInTicks,float netHeadYaw,float headPitch){
        float t=ageInTicks*0.020F;
        float pet=entity.getPetTicks()>0?(float)Math.sin((32-entity.getPetTicks())/32.0F*Math.PI):0.0F;
        float movement=(float)Math.min(1.0D,entity.getDeltaMovement().horizontalDistance()*2.0D);
        rootPart.y=-190.0F+(float)Math.sin(t*0.74F)*2.0F+(float)Math.sin(t*0.19F)*0.65F;
        rootPart.x=(float)Math.sin(t*0.18F)*0.6F;
        rootPart.z=(float)Math.cos(t*0.15F)*0.55F;
        rootPart.zRot=(float)Math.sin(t*0.27F)*0.022F;
        head.yRot=netHeadYaw*((float)Math.PI/180.0F)*0.38F+(float)Math.sin(t*0.33F)*0.10F;
        head.xRot=headPitch*((float)Math.PI/180.0F)*0.22F+(float)Math.sin(t*0.45F+0.55F)*0.05F-pet*0.16F;
        head.zRot=(float)Math.sin(t*0.28F)*0.04F;
        jaw.xRot=0.012F+(float)Math.sin(t*0.82F)*0.018F+pet*0.075F;

        for(int i=0;i<neck.length;i++){
            int run=0;
            while(run+1<RUN_STARTS.length && i>=RUN_STARTS[run+1]) run++;
            float corner=i==RUN_STARTS[run]
                    ? (run==0 ? 1.40F : (float)(Math.PI/2.0D)) : 0.0F;
            float phase=t*0.58F-i*0.055F, delayed=t*0.37F-i*0.036F+0.7F;
            neck[i].zRot=corner+(float)Math.sin(phase)*(0.0065F+movement*0.004F);
            neck[i].xRot=(float)Math.sin(delayed)*0.012F;
            neck[i].yRot=(float)Math.sin(phase*0.72F+0.8F)*0.013F;
            float scale=i>=SEGMENTS-TAPER.length?TAPER[i-(SEGMENTS-TAPER.length)]:1.0F;
            neck[i].xScale=scale;
            neck[i].zScale=scale;
        }
    }
}
