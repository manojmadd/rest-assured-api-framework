function fn() {
  // Lives at the classpath root because that is where Karate looks for it.
  // Base URL follows the same -Dtarget / -Dapi.baseUrl switches as the Java layer.
  var target = karate.properties['target'] || 'main';
  var baseUrl = karate.properties['api.baseUrl'];
  if (!baseUrl) {
    baseUrl = target === 'with-bugs'
      ? 'https://api-with-bugs.practicesoftwaretesting.com'
      : 'https://api.practicesoftwaretesting.com';
  }
  karate.configure('connectTimeout', 5000);
  karate.configure('readTimeout', 20000);
  karate.configure('headers', { Accept: 'application/json' });
  return { baseUrl: baseUrl };
}
