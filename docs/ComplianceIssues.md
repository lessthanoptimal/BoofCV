# Compliance Issues

Known places where existing code doesn't follow [CodingStandards.md](../CodingStandards.md). Remove an entry once it's
fixed.

## Concurrent and Platform Repeatability

- `AssociateNearestNeighbor_MT`: match order changes between runs
- `ComputeMeanTuple_MT_F32`, `ComputeMeanTuple_MT_F64`: single != multi thread
- `TestComputeMeanTuple_MT_F32`, `TestComputeMeanTuple_MT_F64`: non-zero tolerance
- `FactoryTupleCluster.kmeans()` with `TupleDesc_U8`: single != multi thread
