package com.xiaohe66.mc.meteor.lotus.bo;

/**
 * A rectangular region expressed as offsets from an origin position.
 *
 * <p>Kept as a record to mirror the original class shape: the components,
 * accessors, {@code equals}, {@code hashCode} and {@code toString} are the
 * record-generated ones.</p>
 */
public record OffsetRegion(int minX, int minY, int minZ, int maxX, int maxY, int maxZ) {
}
