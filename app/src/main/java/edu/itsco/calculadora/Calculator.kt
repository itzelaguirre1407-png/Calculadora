package edu.itsco.calculadora

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

private val RosaPalo    = Color(0xFFF4A7B9)
private val Lila        = Color(0xFFB39DDB)
private val TextoOscuro = Color(0xFF212121)
private val TextoGris   = Color(0xFF9E9E9E)

private class Parser(private val expr: String) {
    private var pos = 0

    fun parse(): Double = parseExpr()

    private fun parseExpr(): Double {
        var left = parseTerm()
        while (pos < expr.length && (expr[pos] == '+' || expr[pos] == '-')) {
            val op = expr[pos++]
            left = if (op == '+') left + parseTerm() else left - parseTerm()
        }
        return left
    }

    private fun parseTerm(): Double {
        var left = parseFactor()
        while (pos < expr.length && (expr[pos] == '*' || expr[pos] == '/')) {
            val op = expr[pos++]
            left = if (op == '*') left * parseFactor() else left / parseFactor()
        }
        return left
    }

    private fun parseFactor(): Double {
        if (pos < expr.length && expr[pos] == '-') { pos++; return -parseFactor() }
        if (pos < expr.length && expr[pos] == '(') {
            pos++
            val v = parseExpr()
            if (pos < expr.length && expr[pos] == ')') pos++
            return v
        }
        return parseNumber()
    }

    private fun parseNumber(): Double {
        val start = pos
        while (pos < expr.length && (expr[pos].isDigit() || expr[pos] == '.')) pos++
        if (pos == start) return 0.0
        return expr.substring(start, pos).toDouble()
    }
}

private fun calcular(expr: String): Double = Parser(expr).parse()

@Composable
fun CalculatorScreen() {

    var expression      by remember { mutableStateOf("") }
    var currentNum      by remember { mutableStateOf("0") }
    var openParens      by remember { mutableStateOf(0) }
    var resultShown     by remember { mutableStateOf(false) }
    var pendingOp       by remember { mutableStateOf(true) }
    var justClosedParen by remember { mutableStateOf(false) }
    var cCount          by remember { mutableStateOf(0) }

    fun fmt(v: Double): String =
        if (v == v.toLong().toDouble()) v.toLong().toString()
        else "%.10f".format(v).trimEnd('0').trimEnd('.')

    fun displayExpr() = expression.replace("*", "×").replace("/", "÷")

    fun onDigit(d: String) {
        cCount = 0
        if (resultShown) {
            expression = ""; currentNum = d; openParens = 0
            pendingOp = false; justClosedParen = false; resultShown = false
            return
        }
        justClosedParen = false
        currentNum = if (pendingOp || currentNum == "0") d else currentNum + d
        if (pendingOp) pendingOp = false
    }

    fun onOperator(op: String) {
        cCount = 0
        if (resultShown) { expression = currentNum; resultShown = false; pendingOp = false; justClosedParen = false }
        when {
            justClosedParen -> { expression += op }
            pendingOp       -> { if (expression.isNotEmpty()) expression = expression.dropLast(1) + op }
            else            -> { expression += currentNum + op }
        }
        currentNum      = "0"
        pendingOp       = true
        justClosedParen = false
    }

    fun onParen() {
        cCount = 0
        if (resultShown) {
            expression = ""; currentNum = "0"; openParens = 0
            pendingOp = true; justClosedParen = false; resultShown = false
        }
        if (openParens > 0 && !pendingOp && !justClosedParen) {
            expression     += currentNum + ")"
            currentNum      = "0"
            openParens--
            pendingOp       = false
            justClosedParen = true
        } else if (openParens > 0 && justClosedParen) {
            expression     += ")"
            openParens--
            justClosedParen = openParens > 0
        } else {
            if (!pendingOp && !justClosedParen && currentNum != "0") {
                expression += currentNum + "*("
            } else if (justClosedParen) {
                expression += "*("
            } else {
                expression += "("
            }
            currentNum      = "0"
            openParens++
            pendingOp       = true
            justClosedParen = false
        }
    }

    fun onDot() {
        cCount = 0
        justClosedParen = false
        if (resultShown) { expression = ""; currentNum = "0."; resultShown = false; pendingOp = false; return }
        if (pendingOp) { currentNum = "0."; pendingOp = false; return }
        if (!currentNum.contains(".")) currentNum += "."
    }

    fun onPlusMinus() {
        cCount = 0
        currentNum = if (currentNum.startsWith("-")) currentNum.drop(1)
        else if (currentNum != "0") "-$currentNum"
        else currentNum
    }

    fun onPercent() {
        cCount = 0
        val v = currentNum.toDoubleOrNull() ?: return
        currentNum = fmt(v / 100)
    }

    fun onEquals() {
        cCount = 0
        val tail = when {
            justClosedParen -> ""
            pendingOp       -> ""
            else            -> currentNum
        }
        var full = expression + tail
        repeat(openParens) { full += ")" }
        if (full.isEmpty()) return
        val res = try { calcular(full) } catch (e: Exception) { return }
        expression      = full
        currentNum      = fmt(res)
        pendingOp       = false
        justClosedParen = false
        resultShown     = true
        openParens      = 0
    }

    fun onC() {
        cCount++
        if (cCount == 1) {
            currentNum = "0"; pendingOp = false
            justClosedParen = false; resultShown = false
        } else {
            expression = ""; currentNum = "0"; openParens = 0
            pendingOp = true; justClosedParen = false
            resultShown = false; cCount = 0
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.White)
            .padding(12.dp),
        verticalArrangement = Arrangement.SpaceBetween
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
                .padding(horizontal = 8.dp),
            verticalArrangement = Arrangement.Bottom,
            horizontalAlignment = Alignment.End
        ) {
            Text(
                text      = displayExpr(),
                color     = TextoGris,
                fontSize  = 22.sp,
                maxLines  = 2,
                overflow  = TextOverflow.Ellipsis,
                textAlign = TextAlign.End,
                modifier  = Modifier.fillMaxWidth()
            )
            Spacer(Modifier.height(4.dp))
            Text(
                text       = currentNum,
                color      = TextoOscuro,
                fontSize   = 52.sp,
                fontWeight = FontWeight.Bold,
                maxLines   = 1,
                overflow   = TextOverflow.Ellipsis,
                textAlign  = TextAlign.End,
                modifier   = Modifier.fillMaxWidth()
            )
            Spacer(Modifier.height(12.dp))
        }

        Column(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                CalcButton("C",   Modifier.weight(1f), Lila,     Color.White) { onC() }
                CalcButton("( )", Modifier.weight(1f), RosaPalo, TextoOscuro) { onParen() }
                CalcButton("%",   Modifier.weight(1f), RosaPalo, TextoOscuro) { onPercent() }
                CalcButton("÷",   Modifier.weight(1f), RosaPalo, TextoOscuro) { onOperator("/") }
            }
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                CalcButton("7", Modifier.weight(1f), RosaPalo, TextoOscuro) { onDigit("7") }
                CalcButton("8", Modifier.weight(1f), RosaPalo, TextoOscuro) { onDigit("8") }
                CalcButton("9", Modifier.weight(1f), RosaPalo, TextoOscuro) { onDigit("9") }
                CalcButton("×", Modifier.weight(1f), RosaPalo, TextoOscuro) { onOperator("*") }
            }
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                CalcButton("4", Modifier.weight(1f), RosaPalo, TextoOscuro) { onDigit("4") }
                CalcButton("5", Modifier.weight(1f), RosaPalo, TextoOscuro) { onDigit("5") }
                CalcButton("6", Modifier.weight(1f), RosaPalo, TextoOscuro) { onDigit("6") }
                CalcButton("−", Modifier.weight(1f), RosaPalo, TextoOscuro) { onOperator("-") }
            }
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                CalcButton("1", Modifier.weight(1f), RosaPalo, TextoOscuro) { onDigit("1") }
                CalcButton("2", Modifier.weight(1f), RosaPalo, TextoOscuro) { onDigit("2") }
                CalcButton("3", Modifier.weight(1f), RosaPalo, TextoOscuro) { onDigit("3") }
                CalcButton("+", Modifier.weight(1f), RosaPalo, TextoOscuro) { onOperator("+") }
            }
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                CalcButton("+/-", Modifier.weight(1f), RosaPalo, TextoOscuro) { onPlusMinus() }
                CalcButton("0",  Modifier.weight(1f), RosaPalo, TextoOscuro) { onDigit("0") }
                CalcButton(".",  Modifier.weight(1f), RosaPalo, TextoOscuro) { onDot() }
                CalcButton("=",  Modifier.weight(1f), Lila,     Color.White) { onEquals() }
            }
        }
    }
}

@Composable
fun CalcButton(
    label    : String,
    modifier : Modifier = Modifier,
    bgColor  : Color,
    textColor: Color,
    onClick  : () -> Unit
) {
    Button(
        onClick   = onClick,
        modifier  = modifier.aspectRatio(1f),
        shape     = CircleShape,
        colors    = ButtonDefaults.buttonColors(containerColor = bgColor),
        elevation = ButtonDefaults.buttonElevation(defaultElevation = 4.dp)
    ) {
        Text(
            text       = label,
            fontSize   = if (label == "+/-" || label == "( )") 18.sp else 24.sp,
            fontWeight = FontWeight.Bold,
            color      = textColor
        )
    }
}