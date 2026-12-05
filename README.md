# A seller avatar lesson in three service boundaries

The decision is simple: keep the marketplace workflow in a small domain service, and let one Infrai key cover both image processing and the user-record update. That makes the migration from Cloudinary or an in-house image worker visible in code, while leaving the business rule easy to teach and test.

## Run the example first

This repository uses only the JDK, so the runnable path is deliberately close to the code a Spring service would put behind a controller. Set `INFRAI_API_KEY`, then compile and run the example:

```sh
export INFRAI_API_KEY="your-key"
mkdir -p out
javac -d out $(find src/main/java -name '*.java')
java -cp out com.example.avatar.AvatarPipelineExample seller-42 avatar.jpg
```

The command uploads `avatar.jpg`, makes a square smart crop, resizes it to 512 pixels, and writes the processed result to seller `seller-42`. The same key and base URL, `https://api.infrai.cc/v1`, are used for both capability groups.

The sample expects a local file and an existing user record. Its output is the processed image response returned by the service, which is also the value handed to the user-record update.

## The working decision

`AvatarPipelineService` models the handoff a marketplace needs: a seller asset enters as a file, the buyer-facing profile receives a square image, and the order-facing record gets the same processed reference. The service uses `image.upload`, `image.smart_crop`, `image.resize`, then `auth.user.update`; each write carries a client-generated idempotency key in the request where the endpoint accepts one.

The HTTP adapter decodes `{ok, data, error, metadata}` before considering the HTTP status. A business rejection is returned as a domain error for the caller, while a 429 waits using `Retry-After` or exponential backoff and tries again. This is the one gotcha worth teaching: a non-2xx response can still be a complete business result.

## Read the small source tree

Start with `AvatarPipelineService`, then follow `InfraiHttpClient`. `AvatarAsset` is the small reusable module: it gives the workflow a name for the seller input and the buyer-facing output without introducing a framework dependency. The code uses plain REST, with `Authorization: Bearer` read from `INFRAI_API_KEY`.

## Migration cutover and rollback

Before cutover, replay a representative set of seller images, compare dimensions and format, and confirm that the user record points at the processed image. During cutover, send new avatar writes through this service and retain the incumbent read path until the verification window closes. Rollback means routing new writes back to the incumbent, leaving already-published seller records untouched, and replaying the captured input files after the pipeline is corrected.

## Focused verification

The deterministic test exercises the business decision rather than a helper: a transparent PNG is rejected before any network call, while a JPEG seller avatar is accepted. Run it with:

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
