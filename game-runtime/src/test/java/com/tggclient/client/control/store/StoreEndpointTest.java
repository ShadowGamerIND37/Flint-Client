package com.tggclient.client.control.store;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.net.URI;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.Test;

class StoreEndpointTest {
	private static final StoreEndpoint STORE = StoreEndpoint.defaults();
	private static final String SUPABASE = "https://abcdefghijklmnopqrst.supabase.co/storage/v1/object/public/cosmetic-assets/";

	@Test
	void theDefaultIsTheStoreItself() {
		assertEquals("https://tgglauncher.netlify.app", STORE.origin());
		assertEquals("tgglauncher.netlify.app", STORE.host());
	}

	@Test
	void productionBrowserPagesUseThePublicWebsiteAliasButStoreApisKeepTheirOrigin() {
		assertEquals("https://tgglauncher.netlify.app/cosmetics/flint-bound-4b8ra/", StoreEndpoint.browserUrl("https://tgglauncher.netlify.app/cosmetics/flint-bound-4b8ra/"));
		assertEquals("https://tgglauncher.netlify.app/cosmetics/?for=gift&to=abc", StoreEndpoint.browserUrl("https://tgglauncher.netlify.app/cosmetics/?for=gift&to=abc"));
		assertEquals("https://tgglauncher.netlify.app/api/v1/catalog/cosmetics/", StoreEndpoint.defaults().origin() + "/api/v1/catalog/cosmetics/");
		assertEquals("https://staging.example.workers.dev/cosmetics/item/", StoreEndpoint.browserUrl("https://staging.example.workers.dev/cosmetics/item/"));
		assertEquals("https://tgglauncher.netlify.app.evil.example/cosmetics/item/", StoreEndpoint.browserUrl("https://tgglauncher.netlify.app.evil.example/cosmetics/item/"));
	}

	@Test
	void aBaseIsAnHttpsOriginOrHttpOnLoopbackOnly() {
		assertNotNull(StoreEndpoint.parse("https://tgglauncher.netlify.app/", "t"));
		assertNotNull(StoreEndpoint.parse("https://tggclient-store-website-preview.example.workers.dev", "t"));
		assertNotNull(StoreEndpoint.parse("http://127.0.0.1:8787", "t"));
		assertNotNull(StoreEndpoint.parse("http://localhost:3000/", "t"));
		assertNull(StoreEndpoint.parse("http://tgglauncher.netlify.app", "t"), "no plain http off this computer");
		assertNull(StoreEndpoint.parse("https://tgglauncher.netlify.app/api", "t"), "an origin, not a path");
		assertNull(StoreEndpoint.parse("https://tgglauncher.netlify.app/?x=1", "t"));
		assertNull(StoreEndpoint.parse("https://user:pw@tgglauncher.netlify.app", "t"));
		assertNull(StoreEndpoint.parse("https://tgglauncher.netlify.app/#x", "t"));
		assertNull(StoreEndpoint.parse("ftp://tgglauncher.netlify.app", "t"));
		assertNull(StoreEndpoint.parse("file:///etc/passwd", "t"));
		assertNull(StoreEndpoint.parse("javascript:alert(1)", "t"));
		assertNull(StoreEndpoint.parse("https://", "t"));
		assertNull(StoreEndpoint.parse("", "t"));
		assertNull(StoreEndpoint.parse(null, "t"));
	}

	@Test
	void theLookupAsksForEveryPlayerInOneQuery() {
		UUID a = UUID.fromString("069A79F4-44E9-4726-A5BE-FCA90E38AAF5");
		UUID b = UUID.fromString("853c80ef-3c37-49fd-aa49-938b674adae6");
		assertEquals("https://tgglauncher.netlify.app/api/v1/players/cosmetics/?uuids=069a79f4-44e9-4726-a5be-fca90e38aaf5,"
			+ "853c80ef-3c37-49fd-aa49-938b674adae6", STORE.cosmeticsLookup(List.of(a, b)).toString());
		StoreEndpoint local = StoreEndpoint.parse("http://127.0.0.1:8787/", "t");
		assertEquals("http://127.0.0.1:8787/api/v1/players/cosmetics/?uuids=069a79f4-44e9-4726-a5be-fca90e38aaf5",
			local.cosmeticsLookup(List.of(a)).toString());
	}

	@Test
	void assetsComeFromTheStoreOrItsSupabaseBucketOnly() {
		assertTrue(STORE.allowsAsset(URI.create("https://tgglauncher.netlify.app/test-capes/ember-cape.png")));
		assertFalse(STORE.allowsAsset(URI.create("https://STORE.flintclient.com:443/test-capes/ember-cape.png")), "the retired TGGClient Store origin is not trusted");
		assertFalse(STORE.allowsAsset(URI.create("https://tgglauncher.netlify.app:8443/test-capes/ember-cape.png")), "the Store alias has one TLS origin");
		assertTrue(STORE.allowsAsset(URI.create(SUPABASE + "staff/123/cape.png")));
		assertFalse(STORE.allowsAsset(URI.create("https://evil.example/cape.png")));
		assertFalse(STORE.allowsAsset(URI.create("https://tgglauncher.netlify.app.evil.example/cape.png")));
		assertFalse(STORE.allowsAsset(URI.create("http://tgglauncher.netlify.app/test-capes/ember-cape.png")), "never downgraded to http");
		assertFalse(STORE.allowsAsset(URI.create("https://tgglauncher.netlify.app:8443/cape.png")), "another port is another origin");
		assertFalse(STORE.allowsAsset(URI.create("https://user@tgglauncher.netlify.app/cape.png")));
		assertFalse(STORE.allowsAsset(URI.create("https://tgglauncher.netlify.app/cape.png?x=1")));
		assertFalse(STORE.allowsAsset(URI.create("https://tgglauncher.netlify.app/a/../cape.png")));
		assertFalse(STORE.allowsAsset(URI.create("https://tgglauncher.netlify.app/a/%2e%2e/cape.png")));
		assertFalse(STORE.allowsAsset(URI.create("https://tgglauncher.netlify.app/a//cape.png")));
		assertFalse(STORE.allowsAsset(URI.create("https://abcdefghijklmnopqrst.supabase.co/storage/v1/object/public/other-bucket/x.png")));
		assertFalse(STORE.allowsAsset(URI.create("https://abcdefghijklmnopqrst.supabase.co/storage/v1/object/sign/cosmetic-assets/x.png")));
		assertFalse(STORE.allowsAsset(URI.create("http://abcdefghijklmnopqrst.supabase.co/storage/v1/object/public/cosmetic-assets/x.png")));
		assertFalse(STORE.allowsAsset(URI.create("https://evil.supabase.co.example/storage/v1/object/public/cosmetic-assets/x.png")));
		assertFalse(STORE.allowsAsset(URI.create(SUPABASE)), "the bucket itself isn't a file");
		assertFalse(STORE.allowsAsset(URI.create("file:///C:/cape.png")));
		assertFalse(STORE.allowsAsset(null));
		StoreEndpoint local = StoreEndpoint.parse("http://127.0.0.1:8787", "t");
		assertTrue(local.allowsAsset(URI.create("http://127.0.0.1:8787/test-capes/ember-cape.png")));
		// A Store on this computer may serve files from its local gateway on another port (development only)...
		assertTrue(local.allowsAsset(URI.create("http://127.0.0.1:54321/storage/v1/object/public/cosmetic-assets/models/a.png")));
		assertFalse(local.allowsAsset(URI.create("http://evil.example:54321/a.png")));
		// ...a released Store never from this computer.
		assertFalse(STORE.allowsAsset(URI.create("http://127.0.0.1:54321/storage/v1/object/public/cosmetic-assets/models/a.png")));
		assertFalse(local.allowsAsset(URI.create("http://192.168.1.1/cape.png")));
	}

	@Test
	void onlyLocalhostAndLoopbackMayBePlainHttp() {
		assertNull(StoreEndpoint.parse("http://[::1]:8787", "t"));
		assertNull(StoreEndpoint.parse("http://192.168.1.10:8787", "t"));
		assertTrue(StoreEndpoint.parse("http://127.0.0.1:8787", "t").loopback());
		assertFalse(STORE.loopback());
		assertEquals("https://tgglauncher.netlify.app/api/v1/players/cosmetics/", STORE.publicCosmeticsUrl());
	}

	@Test
	void tggclientsAssetCdnIsAllowedOverHttpsOnly() {
		assertTrue(STORE.allowsAsset(URI.create("https://assets.flintclient.com/cosmetic-assets/animated/a.png")));
		assertTrue(STORE.allowsAsset(URI.create("https://ASSETS.flintclient.com/x.png")));
		assertFalse(STORE.allowsAsset(URI.create("http://assets.flintclient.com/x.png")), "never http");
		assertFalse(STORE.allowsAsset(URI.create("https://assets.flintclient.com:443/x.png")), "no port");
		assertFalse(STORE.allowsAsset(URI.create("https://assets.flintclient.com:8443/x.png")));
		assertFalse(STORE.allowsAsset(URI.create("https://assets.flintclient.com/x.png?v=1")), "no query");
		assertFalse(STORE.allowsAsset(URI.create("https://user:pw@assets.flintclient.com/x.png")), "no credentials");
		assertFalse(STORE.allowsAsset(URI.create("https://assets.flintclient.com/")), "the root isn't a file");
		assertFalse(STORE.allowsAsset(URI.create("https://assets.flintclient.com/a/../x.png")));
		assertFalse(STORE.allowsAsset(URI.create("https://assets.flintclient.com.evil.example/x.png")));
		assertFalse(STORE.allowsAsset(URI.create("https://evilassets.flintclient.com/x.png")));
	}
}
