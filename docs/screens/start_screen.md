# Start Screen

Acts as the central hub for the IhreApotheken experience, giving users quick access to:
  * Pharmacy details
  * Search and filter products
  * Scan prescriptions
  * Recent orders
  * Cart
  * Product recommendations

The start screen is part of the core package, `appsdk_v2_flutter_plugin`. Some of its sections are shown only when the
module they need is registered, e.g. the cart button with `ia_ordering`.

## Launch
```dart
await IaSdk.instance.launchStartRoute();
```

## Platform view
The start screen embedded in a tab bar with `IaStartScreen`.

```dart
Scaffold(
  body: IndexedStack(
    index: _selectedIndex,
    children: const [
      IaStartScreen(),
      // Your other tabs.
    ],
  ),
  bottomNavigationBar: NavigationBar(
    selectedIndex: _selectedIndex,
    onDestinationSelected: (index) => setState(() => _selectedIndex = index),
    destinations: const [
      NavigationDestination(icon: Icon(Icons.home), label: 'Home'),
      // Your other tabs.
    ],
  ),
)
```

## Custom product grid
You can recommend your own products on the start screen. The grid is shown above "Aktuelle Angebote" and has the same
"Mehr laden" and "Alle ansehen" actions as the other product grids there.

```dart
await IaSdk.instance.overTheCounter.setStartScreenCustomProductGrid(
  const IaCustomProductGrid(
    title: 'Empfohlene Produkte',
    pzns: ['03464237', '00958281'],
  ),
);
```

- Requires the `ia_over_the_counter` package. Call it after `IaSdk.instance.initialize`, on Android earlier calls are
  ignored.
- Products are shown in the order of the given PZNs. Blank PZNs are ignored, and the grid is shown only if at least one
  PZN is not blank.
- Product details (e.g. price and availability) always come from the user's selected pharmacy.
- The grid is kept in memory only, so set it again on every app start.
- You can set it at any time after initialization, e.g. once the PZNs have loaded from your backend. If the start screen
  is already open, it updates.
- Pass `null` to remove the grid.

> [!NOTE]
> Read [Presentation](../presentation.md) in order to understand how IA SDK screens can be presented in your app.
