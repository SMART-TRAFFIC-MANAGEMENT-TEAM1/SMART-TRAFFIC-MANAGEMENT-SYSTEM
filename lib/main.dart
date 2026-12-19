import 'package:flutter/foundation.dart' show kIsWeb;
import 'package:flutter/material.dart';
import 'package:http/http.dart' as http;
import 'services/traffic_repository.dart';
import 'services/demo_traffic_repository.dart';
import 'services/live_traffic_repository.dart';
import 'theme/app_theme.dart';
import 'screens/main_navigation_screen.dart';

/// Tries to reach the Java API server. Falls back to Demo mode if unavailable.
Future<TrafficRepository> _buildRepository() async {
  // 1. Explicit API_URL provided at build/run time via --dart-define=API_URL=...
  if (kApiServerUrl.isNotEmpty) {
    try {
      final base = kApiServerUrl.endsWith('/')
          ? kApiServerUrl.substring(0, kApiServerUrl.length - 1)
          : kApiServerUrl;
      final statusUrl = base.endsWith('/api') ? '$base/status' : '$base/api/status';
      final res = await http.get(Uri.parse(statusUrl)).timeout(const Duration(seconds: 4));
      if (res.statusCode == 200) {
        debugPrint('[App] Reached API via API_URL ($statusUrl)');
        return LiveTrafficRepository();
      }
    } catch (e) {
      debugPrint('[App] Could not connect to API_URL: $e');
    }
  }

  // 2. Flutter Web same-origin detection (e.g., deployed with reverse proxy / Nginx)
  if (kIsWeb) {
    try {
      final origin = Uri.base.origin;
      final res = await http
          .get(Uri.parse('$origin/api/status'))
          .timeout(const Duration(milliseconds: 2500));
      if (res.statusCode == 200) {
        final isSecure = Uri.base.scheme == 'https';
        final wsOrigin = '${isSecure ? "wss" : "ws"}://${Uri.base.host}${Uri.base.hasPort ? ":${Uri.base.port}" : ""}';
        debugPrint('[App] Web same-origin server reachable at $origin');
        return LiveTrafficRepository(
          baseUrl: '$origin/api',
          wsUrl: '$wsOrigin/ws/live',
        );
      }
    } catch (_) {}
  }

  // 3. Test configured hosts (Wi-Fi IP, localhost, or --dart-define=API_HOST)
  final hosts = [
    if (kApiServerHost.isNotEmpty) kApiServerHost,
    '127.0.0.1',
  ];
  for (final host in hosts) {
    try {
      final res = await http
          .get(Uri.parse('http://$host:$kApiServerPort/api/status'))
          .timeout(const Duration(milliseconds: 1800));
      if (res.statusCode == 200) {
        debugPrint('[App] Live server reachable on $host → using LiveTrafficRepository');
        return LiveTrafficRepository(serverHost: host, serverPort: kApiServerPort);
      }
    } catch (_) {}
  }

  debugPrint('[App] Server not reachable → using DemoTrafficRepository');
  return DemoTrafficRepository();
}

void main() async {
  WidgetsFlutterBinding.ensureInitialized();
  final repository = await _buildRepository();
  runApp(IntelligentTrafficApp(repository: repository));
}

class IntelligentTrafficApp extends StatefulWidget {
  final TrafficRepository repository;

  const IntelligentTrafficApp({
    super.key,
    required this.repository,
  });

  @override
  State<IntelligentTrafficApp> createState() => _IntelligentTrafficAppState();
}

class _IntelligentTrafficAppState extends State<IntelligentTrafficApp> {
  ThemeMode _themeMode = ThemeMode.dark;

  void _handleThemeModeChanged(ThemeMode mode) {
    setState(() {
      _themeMode = mode;
    });
  }

  @override
  void dispose() {
    widget.repository.dispose();
    super.dispose();
  }

  @override
  Widget build(BuildContext context) {
    return MaterialApp(
      title: 'Intelligent Traffic Management',
      debugShowCheckedModeBanner: false,
      theme: AppTheme.lightTheme,
      darkTheme: AppTheme.darkTheme,
      themeMode: _themeMode,
      home: MainNavigationScreen(
        repository: widget.repository,
        currentThemeMode: _themeMode,
        onThemeModeChanged: _handleThemeModeChanged,
      ),
    );
  }
}
