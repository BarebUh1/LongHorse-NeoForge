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
    private static final int[] RUN_STARTS = {0, 64, 138, 202, 256, 274};
    private static final int MANE_START = 8;
    private static final int MANE_STEP = 9;
    private static final int MANE_COUNT = 30;
    private static final float[] TAPER = {1.00F,0.96F,0.89F,0.80F,0.69F,0.57F,0.44F,0.32F,0.21F,0.12F,0.05F,0.0F};

    private final ModelPart rootPart, head, jaw;
    private final ModelPart[] neck = new ModelPart[SEGMENTS];
    private final ModelPart[] mane = new ModelPart[MANE_COUNT];
    private final int[] maneOwners = new int[MANE_COUNT];

    public LongHorseModel(ModelPart root) {
        rootPart = root;
        head = root.getChild("head");
        jaw = head.getChild("lower_jaw");
        neck[0] = head.getChild("neck_000");
        for (int i = 1; i < neck.length; i++) {
            neck[i] = neck[i - 1].getChild(String.format("neck_%03d", i));
        }
        for (int j = 0; j < MANE_COUNT; j++) {
            int owner = MANE_START + j * MANE_STEP;
            maneOwners[j] = owner;
            mane[j] = neck[owner].getChild(String.format("mane_%03d", owner));
        }
    }

    @Override public ModelPart root() { return rootPart; }

    public static LayerDefinition createBodyLayer() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition root = mesh.getRoot();

        // Horse skull: rounded cranium, long wedge-shaped muzzle, prominent cheekbones.
        PartDefinition head = root.addOrReplaceChild("head", CubeListBuilder.create()
                .texOffs(0,18).addBox(-4.0F,-3.9F,-4.7F,8.0F,7.6F,8.6F,new CubeDeformation(0.38F))
                .texOffs(34,18).addBox(-2.2F,-1.55F,-13.6F,4.4F,3.2F,10.2F,new CubeDeformation(0.14F))
                .texOffs(68,18).addBox(-1.85F,-1.15F,-17.0F,3.7F,2.5F,4.2F,new CubeDeformation(0.10F))
                .texOffs(0,48).addBox(-1.45F,-0.82F,-20.0F,2.9F,1.9F,3.2F,new CubeDeformation(0.08F))
                // Raised nasal ridge and paired cheek plates.
                .texOffs(20,36).addBox(-1.20F,-2.05F,-13.2F,2.4F,0.9F,9.0F,new CubeDeformation(0.04F))
                .texOffs(40,36).addBox(-4.95F,-0.35F,-5.3F,1.9F,3.0F,7.4F,new CubeDeformation(0.22F))
                .texOffs(40,36).addBox(3.05F,-0.35F,-5.3F,1.9F,3.0F,7.4F,new CubeDeformation(0.22F))
                // Brow ridges make the eye sockets read as deep cavities.
                .texOffs(20,48).addBox(-4.7F,-4.6F,-4.8F,2.3F,1.8F,7.9F,new CubeDeformation(0.14F))
                .texOffs(20,48).addBox(2.4F,-4.6F,-4.8F,2.3F,1.8F,7.9F,new CubeDeformation(0.14F)),
                PartPose.ZERO);

        head.addOrReplaceChild("left_socket",CubeListBuilder.create().texOffs(0,36)
                .addBox(-1.1F,-1.65F,-2.1F,2.2F,3.3F,4.2F),PartPose.offset(-4.05F,-1.05F,-2.55F));
        head.addOrReplaceChild("right_socket",CubeListBuilder.create().texOffs(0,36)
                .addBox(-1.1F,-1.65F,-2.1F,2.2F,3.3F,4.2F),PartPose.offset(4.05F,-1.05F,-2.55F));
        head.addOrReplaceChild("left_nostril",CubeListBuilder.create().texOffs(0,48)
                .addBox(-0.42F,-0.3F,-0.12F,0.84F,0.6F,0.3F),PartPose.offset(-1.08F,0.18F,-19.85F));
        head.addOrReplaceChild("right_nostril",CubeListBuilder.create().texOffs(0,48)
                .addBox(-0.42F,-0.3F,-0.12F,0.84F,0.6F,0.3F),PartPose.offset(1.08F,0.18F,-19.85F));

        PartDefinition jaw = head.addOrReplaceChild("lower_jaw",CubeListBuilder.create()
                .texOffs(68,18).addBox(-2.25F,0.0F,-9.0F,4.5F,1.7F,11.8F,new CubeDeformation(0.13F))
                .texOffs(84,36).addBox(-1.55F,0.62F,-9.25F,3.1F,0.9F,2.2F),
                PartPose.offset(0.0F,1.6F,-7.5F));
        CubeListBuilder teeth = CubeListBuilder.create();
        float[] toothX={-1.72F,-0.58F,0.58F,1.72F}, toothZ={-7.8F,-5.1F,-2.7F,-7.8F};
        for(int i=0;i<toothX.length;i++) {
            float height=(i==1||i==2)?1.55F:1.15F;
            teeth.texOffs(14,36).addBox(toothX[i]-0.34F,1.03F,toothZ[i],0.68F,height,0.85F);
        }
        jaw.addOrReplaceChild("teeth",teeth,PartPose.ZERO);

        PartDefinition parent=head;
        for(int i=0;i<SEGMENTS;i++) {
            float p=i/(float)(SEGMENTS-1);
            float width=5.95F-p*0.80F+(float)Math.sin(i*0.23F)*0.12F;
            float depth=5.75F-p*0.70F+(float)Math.sin(i*0.19F+0.7F)*0.10F;

            // All neck geometry is mapped to the same aged-ivory tile as the skull.
            CubeListBuilder section=CubeListBuilder.create().texOffs(32,0)
                    .addBox(-width/2.0F,-8.78F,-depth/2.0F,width,10.45F,depth,new CubeDeformation(0.30F))
                    .texOffs(100,36)
                    .addBox(-0.95F,-8.35F,-depth/2.0F-0.18F,1.90F,9.5F,0.42F,new CubeDeformation(0.12F));

            PartPose pivot=i==0?PartPose.offset(0.0F,0.0F,3.25F):PartPose.offset(0.0F,-7.1F,0.0F);
            PartDefinition segment=parent.addOrReplaceChild(String.format("neck_%03d",i),section,pivot);

            // Sparse long black locks: one tuft every nine segments, alternating sides.
            if(i>=MANE_START && i<SEGMENTS-10 && (i-MANE_START)%MANE_STEP==0) {
                int strand=(i-MANE_START)/MANE_STEP;
                float side=(strand%2==0)?-1.0F:1.0F;
                float zOffset=((strand%4)-1.5F)*0.65F;
                int length=13+(strand%4)*3;
                CubeListBuilder lock=CubeListBuilder.create().texOffs(84,36)
                        .addBox(-0.45F,0.0F,-0.42F,0.90F,length,0.84F)
                        .addBox(-0.28F,length-1.0F,-0.28F,0.56F,5.0F,0.56F);
                segment.addOrReplaceChild(String.format("mane_%03d",i),lock,
                        PartPose.offset(side*(width*0.47F),-4.2F,zOffset));
            }
            parent=segment;
        }
        return LayerDefinition.create(mesh,128,128);
    }

    @Override public void setupAnim(LongHorseEntity entity,float limbSwing,float limbSwingAmount,
                                    float ageInTicks,float netHeadYaw,float headPitch) {
        float time=ageInTicks*0.020F;
        float pet=entity.getPetTicks()>0?(float)Math.sin((32-entity.getPetTicks())/32.0F*Math.PI):0.0F;
        float movement=(float)Math.min(1.0D,entity.getDeltaMovement().horizontalDistance()*2.0D);

        rootPart.y=-190.0F+(float)Math.sin(time*0.74F)*2.0F+(float)Math.sin(time*0.19F)*0.65F;
        rootPart.x=(float)Math.sin(time*0.18F)*0.6F;
        rootPart.z=(float)Math.cos(time*0.15F)*0.55F;
        rootPart.zRot=(float)Math.sin(time*0.27F)*0.022F;
        head.yRot=netHeadYaw*((float)Math.PI/180.0F)*0.38F+(float)Math.sin(time*0.33F)*0.10F;
        head.xRot=headPitch*((float)Math.PI/180.0F)*0.22F+(float)Math.sin(time*0.45F+0.55F)*0.05F-pet*0.16F;
        head.zRot=(float)Math.sin(time*0.28F)*0.04F;
        jaw.xRot=0.012F+(float)Math.sin(time*0.82F)*0.018F+pet*0.075F;

        int run=0, maneIndex=0;
        float accumulatedZ=rootPart.zRot+head.zRot;
        for(int i=0;i<neck.length;i++) {
            while(run+1<RUN_STARTS.length && i>=RUN_STARTS[run+1]) run++;
            float corner=i==RUN_STARTS[run]?(run==0?1.40F:(float)(Math.PI/2.0D)):0.0F;
            float phase=time*0.58F-i*0.055F;
            float delayed=time*0.37F-i*0.036F+0.7F;

            neck[i].zRot=corner+(float)Math.sin(phase)*(0.0065F+movement*0.004F);
            neck[i].xRot=(float)Math.sin(delayed)*0.012F;
            neck[i].yRot=(float)Math.sin(phase*0.72F+0.8F)*0.013F;
            accumulatedZ+=neck[i].zRot;

            float scale=i>=SEGMENTS-TAPER.length?TAPER[i-(SEGMENTS-TAPER.length)]:1.0F;
            neck[i].xScale=scale;
            neck[i].zScale=scale;

            if(maneIndex<mane.length && maneOwners[maneIndex]==i) {
                mane[maneIndex].zRot=-accumulatedZ+(float)Math.sin(time*0.72F-maneIndex*0.42F)*0.065F;
                mane[maneIndex].xRot=(float)Math.sin(time*0.55F-maneIndex*0.31F)*0.045F;
                mane[maneIndex].yRot=(float)Math.sin(time*0.47F+maneIndex*0.6F)*0.035F;
                maneIndex++;
            }
        }
    }
}
