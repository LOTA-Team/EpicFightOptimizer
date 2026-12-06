package com.lota.epicfightoptimizer.mixin.client;

import javax.annotation.Nullable;

import org.joml.Matrix3f;
import org.joml.Matrix4f;
import org.joml.Vector3f;
import org.joml.Vector4f;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Overwrite;
import org.spongepowered.asm.mixin.Unique;
import yesman.epicfight.api.client.model.Mesh;
import yesman.epicfight.api.client.model.SkinnedMesh;
import yesman.epicfight.api.client.model.VertexBuilder;
import yesman.epicfight.api.model.Armature;
import yesman.epicfight.api.utils.math.OpenMatrix4f;
import yesman.epicfight.client.renderer.shader.compute.ComputeShaderSetup;
import yesman.epicfight.main.EpicFightSharedConstants;

@Mixin(value = SkinnedMesh.class, remap = false)
abstract class SkinnedMeshMixin {
    @Unique
    private static final OpenMatrix4f[] EPICFIGHTOPTIMIZER_PART_POSES = OpenMatrix4f.allocateMatrixArray(EpicFightSharedConstants.MAX_JOINTS);

    @Unique
    private static final OpenMatrix4f[] EPICFIGHTOPTIMIZER_PART_NORMALS = OpenMatrix4f.allocateMatrixArray(EpicFightSharedConstants.MAX_JOINTS);

    /**
     * @author Codex
     * @reason Avoid recomputing armature transforms for every mesh part when the part does not apply an extra vanilla transform.
     */
    @Overwrite(remap = false)
    public void drawPosed(
        com.mojang.blaze3d.vertex.PoseStack poseStack,
        com.mojang.blaze3d.vertex.VertexConsumer bufferBuilder,
        Mesh.DrawingFunction drawingFunction,
        int packedLight,
        float r,
        float g,
        float b,
        float a,
        int overlay,
        @Nullable Armature armature,
        OpenMatrix4f[] poses
    ) {
        SkinnedMesh self = (SkinnedMesh) (Object) this;
        Matrix4f pose = poseStack.last().pose();
        Matrix3f normal = poseStack.last().normal();
        Vector4f position = new Vector4f();
        Vector3f vertexNormal = new Vector3f();
        OpenMatrix4f[] basePoses = ComputeShaderSetup.TOTAL_POSES;
        OpenMatrix4f[] baseNormals = ComputeShaderSetup.TOTAL_NORMALS;

        for (int i = 0; i < poses.length; i++) {
            basePoses[i].load(poses[i]);

            if (armature != null) {
                basePoses[i].mulBack(armature.searchJointById(i).getToOrigin());
            }

            OpenMatrix4f.removeTranslation(basePoses[i], baseNormals[i]);
        }

        for (SkinnedMesh.SkinnedMeshPart part : self.getAllParts()) {
            if (part.isHidden()) {
                continue;
            }

            OpenMatrix4f transform = part.getVanillaPartTransform();
            OpenMatrix4f[] partPoses = basePoses;
            OpenMatrix4f[] partNormals = baseNormals;

            if (transform != null) {
                partPoses = EPICFIGHTOPTIMIZER_PART_POSES;
                partNormals = EPICFIGHTOPTIMIZER_PART_NORMALS;

                for (int i = 0; i < poses.length; i++) {
                    partPoses[i].load(basePoses[i]);
                    partPoses[i].mulBack(transform);
                    OpenMatrix4f.removeTranslation(partPoses[i], partNormals[i]);
                }
            }

            for (VertexBuilder vertexBuilder : part.getVertices()) {
                self.getVertexPosition(vertexBuilder.position, position, partPoses);
                self.getVertexNormal(vertexBuilder.position, vertexBuilder.normal, vertexNormal, partNormals);

                position.mul(pose);
                vertexNormal.mul(normal);

                drawingFunction.draw(
                    bufferBuilder,
                    position.x,
                    position.y,
                    position.z,
                    vertexNormal.x,
                    vertexNormal.y,
                    vertexNormal.z,
                    packedLight,
                    r,
                    g,
                    b,
                    a,
                    self.uvs()[vertexBuilder.uv * 2],
                    self.uvs()[vertexBuilder.uv * 2 + 1],
                    overlay
                );
            }
        }
    }
}
