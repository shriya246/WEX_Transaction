# Engineering Decisions

## Stack

Spring Boot with JPA and H2. The task is essentially two endpoints and one external API call — no reason to reach for anything heavier. H2 keeps local setup to zero, which is important for a take-home where whoever reviews it should be able to run it with a single command.

Used `RestTemplate` over `WebClient` since the Treasury call is straightforward synchronous HTTP and the added complexity of reactive isn't worth it here.

---

## Validation placement

Put the validation annotations (`@NotBlank`, `@Size`, `@DecimalMin`) only on the request DTO, not on the entity itself. The entity is an internal representation — once data is in the service layer it's already been validated. Duplicating constraints on the entity just adds noise and can cause confusing errors from places you don't expect.

Also dropped `@Digits(integer=10, fraction=2)` from the request. Initially had it there to enforce two decimal places at input, but that would reject `49.999` with a 400 before the service even gets a chance to round it. The rounding happens in the service with `setScale(2, HALF_UP)`, so the constraint was doing more harm than good.

---

## Currency lookup — how I landed on filtering by country

The Treasury API endpoint wasn't immediately obvious. The PDF links to the dataset page, not the API docs directly. First attempt used a path I found referenced elsewhere (`/services/api/v1/...`) which turned out to be wrong — the actual path is `/services/api/fiscal_service/v1/...`. That produced a 404 from the Treasury server itself, which showed up as a 500 in the app since `RestTemplate` throws on 4xx by default.

Once the URL was fixed, the next issue was what to pass as the currency filter. Tried `currency:eq:Canada-Dollar` based on what seemed like a reasonable assumption — turns out the API has no such value. Pulled the full currency list from the API and found it only stores values like `Dollar`, `Euro`, `Yen` — no country prefix at all.

That created a different problem: `Dollar` matches Canada, Australia, Bahamas, and a bunch of others. Looked at the actual response fields and found there's a `country` field alongside `currency`. Switching the filter to `country:eq:Canada` gives exactly one result per reporting period, which is what we need.

So the `currency` query parameter in our API accepts a country name. The parameter is still called `currency` because that's what the requirement describes — we're just passing the country name as the identifier since the Treasury API requires it for unambiguous lookup.

---

## URL encoding issue with page[size]

The Treasury API uses `page[size]` as a pagination parameter. Built the URL initially using `UriComponentsBuilder` which percent-encodes the brackets, turning it into `page%5Bsize%5D` — and the API doesn't accept the encoded form when the brackets are in the parameter name itself.

Switched to building the URL as a plain string and passing it directly to `RestTemplate.getForObject(String, Class)`. That method doesn't re-encode the string, so the brackets go through as-is. Confirmed by testing the raw URL from the terminal first — blank response with encoded brackets, correct JSON response with literal brackets.

---

## Response design for the conversion endpoint

Kept it simple: single GET endpoint with the transaction ID in the path and country as a query param. Returns everything the requirement asks for — id, description, date, original amount, exchange rate used, converted amount, and the currency/country that was requested.

Chose `422 Unprocessable Entity` for the "no rate found" case rather than `404`. The transaction exists — the problem is we can't fulfill the conversion request with the available data. That felt more accurate than implying the resource wasn't found.

---

## Testing approach

Unit tests mock both the repository and the Treasury service so they run fast and offline. This means they wouldn't catch a broken URL or a changed API contract — that's an acceptable tradeoff for a unit test suite. The important behaviors covered are: validation rejection, amount rounding, correct multiplication, the 422 path, and the 404 path.

The controller tests use `@WebMvcTest` which spins up only the web layer, keeping them fast without loading the full application context.
