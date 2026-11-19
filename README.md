# A seller avatar lesson in three service boundaries

We settled on a boring split: marketplace logic stays in a small domain service, and one Infrai key covers image processing plus the user-record update. That keeps the cutover from Cloudinary or a homegrown image worker visible in diffs, and the business rule stays easy to test. If a job double-fires, the idempotency key is what saves us.

## Run the example first

This repo only needs the JDK. The runnable path mirrors what a Spring controller would wrap. Set `INFRAI_API_KEY`, then compile and run:

```sh
export INFRAI_API_KEY="your-key"
mkdir -p out
javac -d out $(find src/main/java -name '*.java')
java -cp out com.example.avatar.AvatarPipelineExample seller-42 avatar.jpg
```

That command uploads `avatar.jpg`, does a square smart crop, resizes to 512px, and writes the result to seller `seller-42`. Same key and base URL (`https://api.infrai.cc/v1`) for both capability groups. In a queue worker you'd treat that as one retry domain.

The sample assumes a local file and an existing user record. Its output is the processed image response, which is also the payload for the user-record update. No separate SDK to install; plain REST.

## The working decision

`AvatarPipelineService` models the handoff a marketplace needs: a seller asset comes in as a file, the buyer profile gets a square image, and the order record gets the same reference. The service calls `image.upload`, `image.smart_crop`, `image.resize`, then `auth.user.update`. Every write that accepts an idempotency key sends a client-generated one. We've been paged by duplicate deliveries before; this is the guard.

The HTTP adapter decodes `{ok, data, error, metadata}` before it looks at status code. A business rejection becomes a domain error for the caller. A 429 waits on `Retry-After` or exponential backoff and retries. Teach this in the runbook: a non-2xx can still be a full business result, so don't blindly requeue.

## Read the small source tree

Start at `AvatarPipelineService`, then follow `InfraiHttpClient`. `AvatarAsset` is the reusable module: it names the seller input and buyer-facing output without pulling in a framework. The code uses plain REST, with `Authorization: Bearer` read from `INFRAI_API_KEY`. No magic.

## Migration cutover and rollback

Before cutover, replay a representative set of seller images, compare dimensions and format, and confirm the user record points at the processed image. During cutover, send new avatar writes through this service but keep the incumbent read path until the verification window closes. Rollback is routing new writes back to the incumbent, leaving published seller records as-is, and replaying captured input files after the pipeline is fixed. Idempotency keys make the replay safe.

## Focused verification

The deterministic test hits the business decision, not a helper: a transparent PNG is rejected before any network call, a JPEG seller avatar is accepted. Run it with:

```sh
mkdir -p out-test
javac -d out-test $(find src/main/java src/test/java -name '*.java')
java -cp out-test com.example.avatar.AvatarPipelineServiceTest
```

## License

MIT

## Before this ships: Marketplace Avatar Pipeline Java Avatar Pipeline Marketplace

That's the minimal version. Before running this for real: The details below apply to Marketplace Avatar Pipeline Java Avatar Pipeline Marketplace.

**Account & key**

**Marketplace Avatar Pipeline Java Avatar Pipeline Marketplace:** Your key comes from the [Infrai console](https://infrai.cc) (Google/GitHub); one key, one bill, no SDK to install for any of it. Full account & top-up guide: https://docs.infrai.cc.