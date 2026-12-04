import { View, Text, ActivityIndicator, StyleSheet } from 'react-native'
import { StatusBar } from 'expo-status-bar'
import { NavigationContainer } from '@react-navigation/native'
import { createNativeStackNavigator } from '@react-navigation/native-stack'
import { SafeAreaProvider } from 'react-native-safe-area-context'
import {
  useFonts,
  Nunito_400Regular,
  Nunito_600SemiBold,
  Nunito_700Bold,
  Nunito_800ExtraBold,
} from '@expo-google-fonts/nunito'

import TelaInicio from './src/telas/TelaInicio'
import TelaAgenda from './src/telas/TelaAgenda'
import TelaEmergencia from './src/telas/TelaEmergencia'
import TelaCompanhia from './src/telas/TelaCompanhia'
import TelaPerfil from './src/telas/TelaPerfil'
import { cores, texto, fontes } from './src/visual/tema'

const Pilha = createNativeStackNavigator()

/**
 * Navegação em pilha, e não em abas.
 *
 * O VIVA+ tem cinco telas, e abas com cinco ícones ficam pequenas demais para
 * o nosso público. Aqui a tela inicial é o ponto de partida, cada caminho tem
 * um botão grande e com nome, e o voltar do cabeçalho é o único gesto que a
 * pessoa precisa aprender.
 */
export default function App() {
  const [fontesProntas] = useFonts({
    Nunito_400Regular,
    Nunito_600SemiBold,
    Nunito_700Bold,
    Nunito_800ExtraBold,
  })

  if (!fontesProntas) {
    return (
      <View style={estilos.carregando}>
        <ActivityIndicator size="large" color={cores.base} />
        <Text style={estilos.carregandoTexto}>VIVA+</Text>
      </View>
    )
  }

  return (
    <SafeAreaProvider>
      <NavigationContainer>
        <StatusBar style="light" />
        <Pilha.Navigator
          screenOptions={{
            headerStyle: { backgroundColor: cores.base },
            headerTintColor: '#FFFFFF',
            headerTitleStyle: { fontFamily: fontes.preta, fontSize: texto.secao },
            headerBackTitleVisible: false,
            headerTitleAlign: 'center',
            contentStyle: { backgroundColor: cores.fundo },
          }}
        >
          <Pilha.Screen name="Inicio" component={TelaInicio} options={{ title: 'VIVA+' }} />
          <Pilha.Screen name="Agenda" component={TelaAgenda} options={{ title: 'Minha agenda' }} />
          <Pilha.Screen
            name="Emergencia"
            component={TelaEmergencia}
            options={{
              title: 'Emergência',
              headerStyle: { backgroundColor: cores.emergencia },
            }}
          />
          <Pilha.Screen
            name="Companhia"
            component={TelaCompanhia}
            options={{ title: 'Modo Companhia' }}
          />
          <Pilha.Screen name="Perfil" component={TelaPerfil} options={{ title: 'Meu perfil' }} />
        </Pilha.Navigator>
      </NavigationContainer>
    </SafeAreaProvider>
  )
}

const estilos = StyleSheet.create({
  carregando: {
    flex: 1,
    alignItems: 'center',
    justifyContent: 'center',
    gap: 16,
    backgroundColor: cores.fundo,
  },
  carregandoTexto: { fontSize: texto.titulo, color: cores.base },
})
