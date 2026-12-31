import 'dart:convert';
import 'dart:io';
import 'dart:ui' as ui;
import 'package:flutter/material.dart';
import 'package:flutter/services.dart';
import 'package:flutter/rendering.dart';
import 'package:flutter_test/flutter_test.dart';
import 'package:kiosk_satellite/core/command_registry.dart';
import 'package:kiosk_satellite/core/event_bus.dart';
import 'package:kiosk_satellite/core/logging.dart';
import 'package:kiosk_satellite/core/app_locales.dart';
import 'package:kiosk_satellite/core/locale_dates.dart';
import 'package:kiosk_satellite/managers/native_dashboards/dashboard_socket.dart';
import 'package:kiosk_satellite/managers/native_dashboards/native_dashboard_manager.dart';
import 'package:kiosk_satellite/managers/native_dashboards/dashboard_model.dart';
import 'package:kiosk_satellite/managers/native_dashboards/plugin_cards.dart';
import 'package:kiosk_satellite/ui/native_dashboard/native_dashboard_overlay.dart';
import 'package:kiosk_satellite/ui/mdi_icon.dart';
import 'package:kiosk_satellite/ui/native_dashboard/dashboard_skins.dart';
import 'package:kiosk_satellite/ui/native_dashboard/popup_card.dart';
import "package:kiosk_satellite/ui/theme.dart";

typedef Doc = Map<String, dynamic>;

final root = Platform.environment['ALARM_PLUGIN']!;
final shots = Platform.environment['ALARM_OUTPUT'];
Doc read(String path) => jsonDecode(File('$root/$path').readAsStringSync());
final manifest = read('kiosk-satellite-plugin.json');

class SocketStub extends DashboardHaSocket {
  SocketStub(Logger log)
    : super(baseUrl: () => '', token: () => '', log: log, onEntities: (_) {});
  @override
  void watch(Set<String> ids, {bool keepOpen = false}) {}
  @override
  Future<Map?> call(
    Map<String, Object?> message, {
    Duration timeout = const Duration(seconds: 15),
  }) async {
    expect(message['type'], isNot('call_service'));
    return null;
  }
}

NativeDashboard dashboard(String skin, String type) =>
    NativeDashboard.fromJson({
      'schema': 1,
      'id': 'home',
      'title': 'Casa',
      'path': 'home',
      'skin': skin,
      'views': [
        {
          'path': 'casa',
          'title': 'Casa',
          'icon': 'mdi:home',
          'max_columns': 1,
          'sections': [
            {
              'column': 0,
              'cards': [
                for (final layout
                    in type.endsWith('/overview')
                        ? ['auto']
                        : ['vertical', 'horizontal'])
                  {
                    'type': type,
                    'layout': layout,
                    'grid_options': {'columns': 12, 'rows': 'auto'},
                  },
              ],
            },
          ],
        },
      ],
    });

Future<void> settle(WidgetTester tester) async {
  for (int i = 0; i < 6; i++) {
    await tester.runAsync(
      () => Future<void>.delayed(const Duration(milliseconds: 35)),
    );
    await tester.pump(const Duration(milliseconds: 120));
  }
  expect(tester.takeException(), isNull);
}

Future<void> save(WidgetTester tester, GlobalKey key, String name) async {
  if (shots == null) return;
  await tester.runAsync(() async {
    final b = key.currentContext!.findRenderObject()! as RenderRepaintBoundary;
    final img = await b.toImage(pixelRatio: 1.5);
    final bytes = await img.toByteData(format: ui.ImageByteFormat.png);
    File('$shots/$name.png').writeAsBytesSync(bytes!.buffer.asUint8List());
    img.dispose();
  });
}

void main() {
  TestWidgetsFlutterBinding.ensureInitialized();
  setUpAll(() async {
    applyAppDateLanguage('it');
    await loadPluginSkins(
      [manifest],
      (id, name) async => File('$root/assets/$name').readAsBytesSync(),
      warn: fail,
    );
    for (final font in ['Rubik', 'PatrickHand', 'MaterialIcons']) {
      final loader = FontLoader(font)
        ..addFont(
          rootBundle.load(
            font == 'MaterialIcons'
                ? 'fonts/MaterialIcons-Regular.otf'
                : 'assets/fonts/$font.ttf',
          ),
        );
      await loader.load();
    }
    await MdiIcons.paths([
      'shield-outline',
      'shield-check-outline',
      'shield-alert-outline',
      'timer-sand',
      'moon-waning-crescent',
      'home-export-outline',
      'lock-open-outline',
      'door-closed',
      'door-open',
      'motion-sensor',
      'wifi-off',
      'alert-outline',
      'garage',
      'access-point',
    ]);
  });
  for (final skin in ['default', 'glass', 'wood', 'notebook']) {
    for (final theme in Brightness.values) {
      final slug = '$skin-${theme.name}';
      testWidgets('Security Overview $slug', (tester) async {
        tester.view.devicePixelRatio = 2;
        tester.view.physicalSize = const Size(1024, 1340);
        addTearDown(tester.view.reset);
        final plugin = dashboardPluginCards['plugin:protect-alarm/overview']!;
        final log = Logger(), bus = EventBus();
        final manager = NativeDashboardManager(
          bus,
          CommandRegistry(log),
          log,
          baseUrl: () => '',
          token: () => '',
          language: () => 'it',
          socket: SocketStub(log),
        );
        manager.socket.connected.value = true;
        final requests = <List>[];
        manager.commands.register(
          Command(
            name: 'runPluginCommand',
            description: 'test',
            handler: (args) async {
              expect(args['command'], 'overview');
              requests.add(args['args'] as List);
              return const CommandResult.ok();
            },
          ),
        );
        final board = dashboard(skin, plugin.type);
        manager.current.value = board;
        final id = GlobalKey(), path = ValueNotifier<String?>('casa');
        void show(String name) {
          final data = read('tests/overview_fixture.json');
          pluginCardData.set('protect-alarm', {
            'panel': {'language': 'it', 'overview': data[name]},
          });
        }

        show('night');
        await tester.pumpWidget(
          RepaintBoundary(
            key: id,
            child: MaterialApp(
              debugShowCheckedModeBanner: false,
              theme: buildTheme(theme),
              locale: const Locale('it'),
              localizationsDelegates: appLocalizationsDelegates,
              supportedLocales: appSupportedLocales,
              home: Scaffold(
                body: NativeDashboardScreen(
                  manager: manager,
                  dashboard: board,
                  viewPath: path,
                ),
              ),
            ),
          ),
        );
        await settle(tester);
        await save(tester, id, '$slug-overview');
        for (final name in [
          'Ingresso',
          'Piano superiore',
          'Piano terra',
          'Porta ingresso',
          'Disimpegno',
          'Ultimo movimento · 2 min fa',
          'Laboratorio',
          'Garage',
          'Porta laterale',
          'Basculante',
          'Night · Stima 3/3',
        ]) {
          expect(find.text(name), findsOneWidget);
        }
        await tester.tap(find.text('Porta ingresso'));
        await tester.pump();
        expect(requests.removeLast(), ['0']);
        await tester.tap(find.text('In evidenza'));
        await tester.pump();
        expect(requests.removeLast(), ['issues']);
        show('open');
        await settle(tester);
        expect(find.textContaining('1 da verificare'), findsOneWidget);
        expect(find.text('Aperta'), findsOneWidget);
        await save(tester, id, '$slug-overview-open');
        show('detail');
        await settle(tester);
        expect(find.textContaining('All’inserimento · Aperta'), findsOneWidget);
        expect(find.text('Disimpegno'), findsNothing);
        expect(find.textContaining('Fonte dell’evento · Home Assistant'), findsOneWidget);
        await save(tester, id, '$slug-overview-detail');
        await tester.tap(find.text('Tutti'));
        await tester.pump();
        expect(requests.removeLast(), ['all']);
        tester.view.physicalSize = const Size(704, 1540);
        show('away');
        await settle(tester);
        expect(find.text('Away · Stima 6/6'), findsOneWidget);
        await save(tester, id, '$slug-overview-away');
        if (shots != null && skin == 'default') {
          tester.view.physicalSize = const Size(800, 1216);
          for (final it in [true, false]) {
            final data = read('tests/overview_fixture.json')['open'];
            if (!it) {
              data['summary'] = 'Night · Estimate 2/3 · 1 to check';
              const labels = {
                'Ingresso': 'Entrance',
                'Piano superiore': 'Upstairs',
                'Piano terra': 'Ground floor',
                'Porta ingresso': 'Front door',
                'Disimpegno': 'Landing',
                'Laboratorio': 'Workshop',
                'Porta laterale': 'Side door',
                'Basculante': 'Garage door',
                'Chiusa': 'Closed',
                'A riposo': 'Idle',
                'Aperta': 'Open',
              };
              for (final zone in data['zones']) {
                zone['name'] = labels[zone['name']];
                for (final row in zone['rows']) {
                  row['name'] = labels[row['name']] ?? row['name'];
                  row['state'] = labels[row['state']];
                  row['event'] = (row['event'] as String)
                      .replaceAll('Ultimo movimento', 'Last motion')
                      .replaceAll('Ultima apertura', 'Last opened')
                      .replaceAll('min fa', 'min ago')
                      .replaceAll('ieri', 'yesterday');
                }
              }
            }
            pluginCardData.set('protect-alarm', {
              'panel': {'language': it ? 'it' : 'en', 'overview': data},
            });
            await settle(tester);
            expect(find.text(it ? 'Aperta' : 'Open'), findsOneWidget);
            expect(find.text(it ? 'Ultimo movimento · 2 min fa' : 'Last motion · 2 min ago'), findsOneWidget);
            await save(tester, id, '$slug-sensors-${it ? "it" : "en"}');
          }
        }
        show('off');
        await settle(tester);
        expect(find.textContaining('Stima'), findsNothing);
        expect(find.text('Porta laterale'), findsOneWidget);
        expect(requests, isEmpty);
        await tester.pumpWidget(const SizedBox());
        await tester.pump();
        path.dispose();
        manager.dispose();
        await bus.dispose();
        await log.dispose();
      });
      testWidgets('Alarm controls $slug', (tester) async {
        tester.view.devicePixelRatio = 2;
        tester.view.physicalSize = const Size(1024, 940);
        addTearDown(tester.view.reset);
        final plugin = dashboardPluginCards['plugin:protect-alarm/control']!;
        final log = Logger(), bus = EventBus();
        final manager = NativeDashboardManager(
          bus,
          CommandRegistry(log),
          log,
          baseUrl: () => '',
          token: () => '',
          language: () => 'it',
          socket: SocketStub(log),
        );
        manager.socket.connected.value = true;
        final requests = <List>[];
        manager.commands.register(
          Command(
            name: 'runPluginCommand',
            description: 'test',
            handler: (args) async {
              expect(args['id'], 'protect-alarm');
              expect(args['command'], 'request');
              requests.add(args['args'] as List);
              return const CommandResult.ok();
            },
          ),
        );
        void setPanel(
          String status, {
          String name = '',
          String note = '',
          bool busy = false,
          bool it = true,
          bool live = true,
          String? profile,
        }) {
          pluginCardData.set('protect-alarm', {
            'panel': {
              'name': name,
              'status': status,
              'live': live,
              'language': it ? 'it' : 'en',
              'busy': busy,
              'locked': status == 'conflict',
              'active': profile ?? (status == 'armed_away' ? 'Away' : 'Night'),
              'note': note,
              'arm': status == 'disarmed',
              'disarm': [
                'armed_away',
                'armed_night',
                'triggered',
              ].contains(status),
            },
          });
        }

        setPanel('disarmed');
        final board = dashboard(skin, plugin.type);
        manager.current.value = board;
        final id = GlobalKey(), path = ValueNotifier<String?>('casa');
        await tester.pumpWidget(
          RepaintBoundary(
            key: id,
            child: MaterialApp(
              debugShowCheckedModeBanner: false,
              theme: buildTheme(theme),
              locale: const Locale('it'),
              localizationsDelegates: appLocalizationsDelegates,
              supportedLocales: appSupportedLocales,
              home: Scaffold(
                body: Stack(
                  children: [
                    NativeDashboardScreen(
                      manager: manager,
                      dashboard: board,
                      viewPath: path,
                    ),
                    NativePopupLayer(manager: manager),
                  ],
                ),
              ),
            ),
          ),
        );
        await settle(tester);
        await save(tester, id, slug);
        expect(find.text('Disinserito'), findsNWidgets(2));
        for (final action in ['Night', 'Away']) {
          await tester.tap(find.text(action).first);
          await tester.pump();
          await tester.tap(find.text(action).last);
          await tester.pump();
          expect(requests.removeLast(), [action]);
          expect(requests.removeLast(), [action]);
        }
        expect(find.textContaining('aperti'), findsNothing);
        setPanel('disarmed', busy: true);
        await settle(tester);
        await tester.tap(find.text('Away').last);
        await tester.pump();
        expect(requests, isEmpty);
        setPanel('armed_night');
        await settle(tester);
        await save(tester, id, '$slug-night');
        expect(find.text('Night inserito'), findsNWidgets(2));
        await tester.tap(find.text('Disinserisci Night'));
        await tester.pump();
        expect(requests.removeLast(), ['Disarm']);
        setPanel('disarmed', name: 'Casa al mare');
        await settle(tester);
        expect(find.text('Casa al mare'), findsNWidgets(2));
        setPanel('conflict');
        await settle(tester);
        expect(find.text('Due profili attivi'), findsNWidgets(2));
        expect(find.text('Disinserisci'), findsNothing);
        setPanel('triggered');
        await settle(tester);
        await save(tester, id, '$slug-triggered');
        expect(find.text('Allarme casa'), findsNWidgets(2));
        expect(find.text('Allarme Night scattato'), findsNWidgets(2));
        for (final paragraph in tester.renderObjectList<RenderParagraph>(
          find.byWidgetPredicate(
            (w) =>
                w is RichText &&
                w.text.toPlainText() == 'Allarme Night scattato',
          ),
        )) {
          expect(paragraph.didExceedMaxLines, isFalse);
        }
        expect(find.text('Night'), findsNothing);
        setPanel('triggered', note: 'PIN errato');
        await settle(tester);
        expect(find.text('PIN errato'), findsNWidgets(2));
        expect(find.text('Allarme Night scattato'), findsNWidgets(2));
        setPanel('triggered', profile: 'Away');
        await settle(tester);
        await save(tester, id, '$slug-breach');
        expect(find.text('Allarme casa'), findsNWidgets(2));
        expect(find.text('Allarme Away scattato'), findsNWidgets(2));
        for (final paragraph in tester.renderObjectList<RenderParagraph>(
          find.byWidgetPredicate(
            (w) =>
                w is RichText &&
                w.text.toPlainText() == 'Allarme Away scattato',
          ),
        )) {
          expect(paragraph.didExceedMaxLines, isFalse);
        }
        expect(find.text('Away'), findsNothing);
        setPanel('armed_away');
        await settle(tester);
        await save(tester, id, '$slug-away');
        if (shots != null && skin == 'default') {
          tester.view.physicalSize = const Size(1024, 492);
          for (final it in [true, false]) {
            setPanel('disarmed', it: it);
            await settle(tester);
            expect(
              find.text(it ? 'Disinserito' : 'Disarmed'),
              findsNWidgets(2),
            );
            await save(tester, id, '$slug-controls-${it ? "it" : "en"}');
            setPanel('triggered', it: it);
            await settle(tester);
            await save(tester, id, '$slug-triggered-${it ? "it" : "en"}');
          }
        }
        tester.view.physicalSize = const Size(704, 1100);
        setPanel('disarmed', live: false, it: false);
        await settle(tester);
        await save(tester, id, '$slug-narrow');
        expect(find.text('Disarmed'), findsNWidgets(2));
        await tester.pumpWidget(const SizedBox());
        await tester.pump();
        path.dispose();
        manager.dispose();
        await bus.dispose();
        await log.dispose();
      });
    }
  }
}
