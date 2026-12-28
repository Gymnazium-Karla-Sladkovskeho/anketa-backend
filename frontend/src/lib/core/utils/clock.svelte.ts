/** Current time that ticks while a component uses it, so date-based lists stay correct. */
export function createClock(interval = 30_000) {
  let now = $state(Date.now());
  $effect(() => {
    const timer = setInterval(() => (now = Date.now()), interval);
    return () => clearInterval(timer);
  });
  return {
    get now() {
      return now;
    }
  };
}
