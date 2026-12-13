import {
  Unit_instancev9v8hjid95df as Unit_instance,
  arrayCopytctsywo3h7gj as arrayCopy,
  VOID3gxj6tk5isa35 as VOID,
  protoOf180f3jzyo7rfj as protoOf,
  coerceIn1xblvmyr0tby6 as coerceIn,
  numberToInt1ygmcfwhs2fkq as numberToInt,
  ensureNotNull1e947j3ixpazm as ensureNotNull,
  initMetadataForClassbxx6q50dy2s7 as initMetadataForClass,
  coerceIn10f36k81le1mm as coerceIn_0,
  to2cs3ny02qtbcb as to,
  initMetadataForObject1cxne3s9w65el as initMetadataForObject,
  sort305ye3gxc8ix as sort,
  isFinite2t9l5a275mxm6 as isFinite,
  toString1pkumu07cwy4m as toString,
  ArrayList_init_$Create$2byt5m5yn22yy as ArrayList_init_$Create$,
  last1vo29oleiqj36 as last,
  first58ocm7j58k3q as first,
  _Char___init__impl__6a9atx2gndcvjvc5pke as _Char___init__impl__6a9atx,
  firstOrNull1gk7vzkf4h3nq as firstOrNull,
  isFinite1tx0gn65nl9tj as isFinite_0,
  roundToLong2s902lrwaad4n as roundToLong,
  Long2qws0ah9gnpki as Long,
  compare2uud5j30pw5xc as compare,
  negate12tprdg5pyd5t as negate,
  fromInt1lka3ktyu79a4 as fromInt,
  divide3tol6kxdi8xn6 as divide,
  modulo3mmbfwxzpcw3a as modulo,
  noWhenBranchMatchedException2a6r7ubxgky5j as noWhenBranchMatchedException,
  StringBuilder_init_$Create$3pdhqn0ol6juo as StringBuilder_init_$Create$,
  THROW_CCE2g6jy02ryeudk as THROW_CCE,
  isCharSequence1ju9jr1w86plq as isCharSequence,
  trim11nh7r46at6sx as trim,
  equals2v6cggk171b6e as equals,
  initMetadataForCompanion1wyw17z38v6ac as initMetadataForCompanion,
  enumEntries20mr21zbe3az4 as enumEntries,
  Enum3alwj03lh1n41 as Enum,
  toString30pk9tzaqopn as toString_0,
  charCodeAt1yspne1d8erbm as charCodeAt,
  Char__toInt_impl_vasixdnyockrdnmht5 as Char__toInt_impl_vasixd,
} from './kotlin-kotlin-stdlib.mjs';
//region block: imports
var imul = Math.imul;
var log10 = Math.log10;
//endregion
//region block: pre-declaration
initMetadataForClass(EulerianRespRateEngine, 'EulerianRespRateEngine', EulerianRespRateEngine);
initMetadataForClass(PpgHeartRateEngine, 'PpgHeartRateEngine', PpgHeartRateEngine);
initMetadataForClass(RppgHeartRateEngine, 'RppgHeartRateEngine', RppgHeartRateEngine);
initMetadataForClass(Biquad, 'Biquad');
initMetadataForClass(SnrResult, 'SnrResult');
initMetadataForObject(SignalFilters, 'SignalFilters');
initMetadataForClass(ThermalRespRateEngine, 'ThermalRespRateEngine', ThermalRespRateEngine);
initMetadataForClass(Sample, 'Sample');
initMetadataForClass(ResampledResult, 'ResampledResult');
initMetadataForClass(TimeSeriesResampler, 'TimeSeriesResampler');
initMetadataForClass(VitalsSessionCoordinator, 'VitalsSessionCoordinator', VitalsSessionCoordinator);
initMetadataForCompanion(Companion);
initMetadataForClass(MeasurementMode, 'MeasurementMode', VOID, Enum);
initMetadataForClass(SignalQualityLevel, 'SignalQualityLevel', VOID, Enum);
initMetadataForClass(VitalStatus, 'VitalStatus', VOID, Enum);
initMetadataForClass(HeartRateEstimate, 'HeartRateEstimate');
initMetadataForClass(RespRateEstimate, 'RespRateEstimate');
initMetadataForClass(ThermalRespRateEstimate, 'ThermalRespRateEstimate');
initMetadataForClass(DualVitalsSnapshot, 'DualVitalsSnapshot');
//endregion
function buildPyramidAndRiesz($this) {
  var inductionVariable = 0;
  var last = $this.j2_1;
  if (inductionVariable < last)
    do {
      var l = inductionVariable;
      inductionVariable = inductionVariable + 1 | 0;
      var lw = $this.l2_1[l];
      var lh = $this.m2_1[l];
      var src = $this.n2_1[l];
      var blur = $this.o2_1[l];
      gaussianBlur5x5($this, src, blur, lw, lh);
      var bp = $this.p2_1[l];
      var inductionVariable_0 = 0;
      var last_0 = src.length - 1 | 0;
      if (inductionVariable_0 <= last_0)
        do {
          var i = inductionVariable_0;
          inductionVariable_0 = inductionVariable_0 + 1 | 0;
          bp[i] = src[i] - blur[i];
        }
         while (inductionVariable_0 <= last_0);
      verticalRiesz5Tap($this, bp, $this.r2_1[l], lw, lh);
      if ((l + 1 | 0) < $this.j2_1) {
        downsample2x($this, blur, $this.n2_1[l + 1 | 0], lw, lh, $this.l2_1[l + 1 | 0], $this.m2_1[l + 1 | 0]);
      }
    }
     while (inductionVariable < last);
}
function swapCurrentToPrev($this) {
  var inductionVariable = 0;
  var last = $this.j2_1;
  if (inductionVariable < last)
    do {
      var l = inductionVariable;
      inductionVariable = inductionVariable + 1 | 0;
      var tmp0 = $this.p2_1[l];
      // Inline function 'kotlin.collections.copyInto' call
      var destination = $this.q2_1[l];
      var endIndex = tmp0.length;
      // Inline function 'kotlin.js.unsafeCast' call
      // Inline function 'kotlin.js.asDynamic' call
      var tmp = tmp0;
      // Inline function 'kotlin.js.unsafeCast' call
      // Inline function 'kotlin.js.asDynamic' call
      arrayCopy(tmp, destination, 0, 0, endIndex);
      var tmp0_0 = $this.r2_1[l];
      // Inline function 'kotlin.collections.copyInto' call
      var destination_0 = $this.s2_1[l];
      var endIndex_0 = tmp0_0.length;
      // Inline function 'kotlin.js.unsafeCast' call
      // Inline function 'kotlin.js.asDynamic' call
      var tmp_0 = tmp0_0;
      // Inline function 'kotlin.js.unsafeCast' call
      // Inline function 'kotlin.js.asDynamic' call
      arrayCopy(tmp_0, destination_0, 0, 0, endIndex_0);
    }
     while (inductionVariable < last);
}
function gaussianBlur5x5($this, src, dst, w, h) {
  var tmp = new Float32Array(imul(w, h));
  var inductionVariable = 0;
  if (inductionVariable < h)
    do {
      var y = inductionVariable;
      inductionVariable = inductionVariable + 1 | 0;
      var off = imul(y, w);
      var inductionVariable_0 = 0;
      if (inductionVariable_0 < w)
        do {
          var x = inductionVariable_0;
          inductionVariable_0 = inductionVariable_0 + 1 | 0;
          // Inline function 'kotlin.math.max' call
          var b = x - 2 | 0;
          var xm2 = Math.max(0, b);
          // Inline function 'kotlin.math.max' call
          var b_0 = x - 1 | 0;
          var xm1 = Math.max(0, b_0);
          var tmp0 = w - 1 | 0;
          // Inline function 'kotlin.math.min' call
          var b_1 = x + 1 | 0;
          var xp1 = Math.min(tmp0, b_1);
          var tmp0_0 = w - 1 | 0;
          // Inline function 'kotlin.math.min' call
          var b_2 = x + 2 | 0;
          var xp2 = Math.min(tmp0_0, b_2);
          tmp[off + x | 0] = (src[off + xm2 | 0] + 4.0 * src[off + xm1 | 0] + 6.0 * src[off + x | 0] + 4.0 * src[off + xp1 | 0] + src[off + xp2 | 0]) * 0.0625;
        }
         while (inductionVariable_0 < w);
    }
     while (inductionVariable < h);
  var inductionVariable_1 = 0;
  if (inductionVariable_1 < h)
    do {
      var y_0 = inductionVariable_1;
      inductionVariable_1 = inductionVariable_1 + 1 | 0;
      // Inline function 'kotlin.math.max' call
      var b_3 = y_0 - 2 | 0;
      var tmp$ret$4 = Math.max(0, b_3);
      var ym2 = imul(tmp$ret$4, w);
      // Inline function 'kotlin.math.max' call
      var b_4 = y_0 - 1 | 0;
      var tmp$ret$5 = Math.max(0, b_4);
      var ym1 = imul(tmp$ret$5, w);
      var y0 = imul(y_0, w);
      var tmp0_1 = h - 1 | 0;
      // Inline function 'kotlin.math.min' call
      var b_5 = y_0 + 1 | 0;
      var tmp$ret$6 = Math.min(tmp0_1, b_5);
      var yp1 = imul(tmp$ret$6, w);
      var tmp0_2 = h - 1 | 0;
      // Inline function 'kotlin.math.min' call
      var b_6 = y_0 + 2 | 0;
      var tmp$ret$7 = Math.min(tmp0_2, b_6);
      var yp2 = imul(tmp$ret$7, w);
      var inductionVariable_2 = 0;
      if (inductionVariable_2 < w)
        do {
          var x_0 = inductionVariable_2;
          inductionVariable_2 = inductionVariable_2 + 1 | 0;
          dst[y0 + x_0 | 0] = (tmp[ym2 + x_0 | 0] + 4.0 * tmp[ym1 + x_0 | 0] + 6.0 * tmp[y0 + x_0 | 0] + 4.0 * tmp[yp1 + x_0 | 0] + tmp[yp2 + x_0 | 0]) * 0.0625;
        }
         while (inductionVariable_2 < w);
    }
     while (inductionVariable_1 < h);
}
function verticalRiesz5Tap($this, bp, dstR2, w, h) {
  var inductionVariable = 0;
  if (inductionVariable < h)
    do {
      var y = inductionVariable;
      inductionVariable = inductionVariable + 1 | 0;
      // Inline function 'kotlin.math.max' call
      var b = y - 2 | 0;
      var tmp$ret$0 = Math.max(0, b);
      var ym2 = imul(tmp$ret$0, w);
      // Inline function 'kotlin.math.max' call
      var b_0 = y - 1 | 0;
      var tmp$ret$1 = Math.max(0, b_0);
      var ym1 = imul(tmp$ret$1, w);
      var y0 = imul(y, w);
      var tmp0 = h - 1 | 0;
      // Inline function 'kotlin.math.min' call
      var b_1 = y + 1 | 0;
      var tmp$ret$2 = Math.min(tmp0, b_1);
      var yp1 = imul(tmp$ret$2, w);
      var tmp0_0 = h - 1 | 0;
      // Inline function 'kotlin.math.min' call
      var b_2 = y + 2 | 0;
      var tmp$ret$3 = Math.min(tmp0_0, b_2);
      var yp2 = imul(tmp$ret$3, w);
      var inductionVariable_0 = 0;
      if (inductionVariable_0 < w)
        do {
          var x = inductionVariable_0;
          inductionVariable_0 = inductionVariable_0 + 1 | 0;
          var d1 = bp[yp1 + x | 0] - bp[ym1 + x | 0];
          var d2 = bp[yp2 + x | 0] - bp[ym2 + x | 0];
          dstR2[y0 + x | 0] = 0.5 * d1 + 0.14 * d2;
        }
         while (inductionVariable_0 < w);
    }
     while (inductionVariable < h);
}
function downsample2x($this, src, dst, sw, sh, dw, dh) {
  var inductionVariable = 0;
  if (inductionVariable < dh)
    do {
      var y = inductionVariable;
      inductionVariable = inductionVariable + 1 | 0;
      var tmp0 = sh - 1 | 0;
      // Inline function 'kotlin.math.min' call
      var b = imul(y, 2);
      var tmp$ret$0 = Math.min(tmp0, b);
      var sy = imul(tmp$ret$0, sw);
      var dy = imul(y, dw);
      var inductionVariable_0 = 0;
      if (inductionVariable_0 < dw)
        do {
          var x = inductionVariable_0;
          inductionVariable_0 = inductionVariable_0 + 1 | 0;
          var tmp0_0 = sw - 1 | 0;
          // Inline function 'kotlin.math.min' call
          var b_0 = imul(x, 2);
          var sx = Math.min(tmp0_0, b_0);
          dst[dy + x | 0] = src[sy + sx | 0];
        }
         while (inductionVariable_0 < dw);
    }
     while (inductionVariable < dh);
}
function estimateZeroCrossingRr($this, x, fs) {
  if (x.length < 30)
    return null;
  var threshold = 0.12 * SignalFilters_instance.w2(x);
  var lastUpIdx = -1;
  var firstUpIdx = -1;
  var crossings = 0;
  var armed = x[0] < -threshold;
  var inductionVariable = 1;
  var last = x.length;
  if (inductionVariable < last)
    do {
      var i = inductionVariable;
      inductionVariable = inductionVariable + 1 | 0;
      if (!armed && x[i] < -threshold) {
        armed = true;
      } else if (armed && x[i] > threshold) {
        if (firstUpIdx < 0)
          firstUpIdx = i;
        lastUpIdx = i;
        crossings = crossings + 1 | 0;
        armed = false;
      }
    }
     while (inductionVariable < last);
  if (crossings < 2 || lastUpIdx <= firstUpIdx)
    return null;
  var spanSec = (lastUpIdx - firstUpIdx | 0) / fs;
  return 60.0 * (crossings - 1 | 0) / spanSec;
}
function EulerianRespRateEngine(width, height) {
  width = width === VOID ? 80 : width;
  height = height === VOID ? 96 : height;
  this.g2_1 = width;
  this.h2_1 = height;
  this.i2_1 = new TimeSeriesResampler(5, 45.0);
  this.j2_1 = 3;
  this.k2_1 = false;
  this.l2_1 = new Int32Array(this.j2_1);
  this.m2_1 = new Int32Array(this.j2_1);
  this.t2_1 = 0;
  this.u2_1 = 0;
  this.v2_1 = false;
  var w = this.g2_1;
  var h = this.h2_1;
  var inductionVariable = 0;
  var last = this.j2_1;
  if (inductionVariable < last)
    do {
      var l = inductionVariable;
      inductionVariable = inductionVariable + 1 | 0;
      // Inline function 'kotlin.math.max' call
      var b = w;
      var tmp$ret$0 = Math.max(4, b);
      this.l2_1[l] = tmp$ret$0;
      // Inline function 'kotlin.math.max' call
      var b_0 = h;
      var tmp$ret$1 = Math.max(4, b_0);
      this.m2_1[l] = tmp$ret$1;
      // Inline function 'kotlin.math.max' call
      var b_1 = w / 2 | 0;
      w = Math.max(4, b_1);
      // Inline function 'kotlin.math.max' call
      var b_2 = h / 2 | 0;
      h = Math.max(4, b_2);
    }
     while (inductionVariable < last);
  var tmp = this;
  var tmp_0 = 0;
  var tmp_1 = this.j2_1;
  // Inline function 'kotlin.arrayOfNulls' call
  var tmp_2 = Array(tmp_1);
  while (tmp_0 < tmp_1) {
    var tmp_3 = tmp_0;
    tmp_2[tmp_3] = new Float32Array(imul(this.l2_1[tmp_3], this.m2_1[tmp_3]));
    tmp_0 = tmp_0 + 1 | 0;
  }
  tmp.n2_1 = tmp_2;
  var tmp_4 = this;
  var tmp_5 = 0;
  var tmp_6 = this.j2_1;
  // Inline function 'kotlin.arrayOfNulls' call
  var tmp_7 = Array(tmp_6);
  while (tmp_5 < tmp_6) {
    var tmp_8 = tmp_5;
    tmp_7[tmp_8] = new Float32Array(imul(this.l2_1[tmp_8], this.m2_1[tmp_8]));
    tmp_5 = tmp_5 + 1 | 0;
  }
  tmp_4.o2_1 = tmp_7;
  var tmp_9 = this;
  var tmp_10 = 0;
  var tmp_11 = this.j2_1;
  // Inline function 'kotlin.arrayOfNulls' call
  var tmp_12 = Array(tmp_11);
  while (tmp_10 < tmp_11) {
    var tmp_13 = tmp_10;
    tmp_12[tmp_13] = new Float32Array(imul(this.l2_1[tmp_13], this.m2_1[tmp_13]));
    tmp_10 = tmp_10 + 1 | 0;
  }
  tmp_9.p2_1 = tmp_12;
  var tmp_14 = this;
  var tmp_15 = 0;
  var tmp_16 = this.j2_1;
  // Inline function 'kotlin.arrayOfNulls' call
  var tmp_17 = Array(tmp_16);
  while (tmp_15 < tmp_16) {
    var tmp_18 = tmp_15;
    tmp_17[tmp_18] = new Float32Array(imul(this.l2_1[tmp_18], this.m2_1[tmp_18]));
    tmp_15 = tmp_15 + 1 | 0;
  }
  tmp_14.q2_1 = tmp_17;
  var tmp_19 = this;
  var tmp_20 = 0;
  var tmp_21 = this.j2_1;
  // Inline function 'kotlin.arrayOfNulls' call
  var tmp_22 = Array(tmp_21);
  while (tmp_20 < tmp_21) {
    var tmp_23 = tmp_20;
    tmp_22[tmp_23] = new Float32Array(imul(this.l2_1[tmp_23], this.m2_1[tmp_23]));
    tmp_20 = tmp_20 + 1 | 0;
  }
  tmp_19.r2_1 = tmp_22;
  var tmp_24 = this;
  var tmp_25 = 0;
  var tmp_26 = this.j2_1;
  // Inline function 'kotlin.arrayOfNulls' call
  var tmp_27 = Array(tmp_26);
  while (tmp_25 < tmp_26) {
    var tmp_28 = tmp_25;
    tmp_27[tmp_28] = new Float32Array(imul(this.l2_1[tmp_28], this.m2_1[tmp_28]));
    tmp_25 = tmp_25 + 1 | 0;
  }
  tmp_24.s2_1 = tmp_27;
}
protoOf(EulerianRespRateEngine).x2 = function () {
  this.i2_1.j1();
  this.k2_1 = false;
  this.t2_1 = 0;
  this.u2_1 = 0;
  this.v2_1 = false;
};
protoOf(EulerianRespRateEngine).d3 = function () {
  return this.i2_1.d3();
};
protoOf(EulerianRespRateEngine).e3 = function (timestampMs, luma) {
  var expected = imul(this.g2_1, this.h2_1);
  if (!(luma.length === expected))
    return false;
  // Inline function 'kotlin.collections.copyInto' call
  var destination = this.n2_1[0];
  var endIndex = luma.length;
  // Inline function 'kotlin.js.unsafeCast' call
  // Inline function 'kotlin.js.asDynamic' call
  var tmp = luma;
  // Inline function 'kotlin.js.unsafeCast' call
  // Inline function 'kotlin.js.asDynamic' call
  arrayCopy(tmp, destination, 0, 0, endIndex);
  buildPyramidAndRiesz(this);
  if (!this.k2_1) {
    swapCurrentToPrev(this);
    this.k2_1 = true;
    return this.i2_1.f3(timestampMs, new Float64Array(5));
  }
  var regionFlowSum = new Float64Array(5);
  var regionWeightSum = new Float64Array(5);
  var inductionVariable = 0;
  var last = this.j2_1;
  if (inductionVariable < last)
    do {
      var l = inductionVariable;
      inductionVariable = inductionVariable + 1 | 0;
      var lw = this.l2_1[l];
      var lh = this.m2_1[l];
      var halfW = lw / 2 | 0;
      var halfH = lh / 2 | 0;
      var scaleFactor = 1 << l;
      var cBp = this.p2_1[l];
      var pBp = this.q2_1[l];
      var cR2 = this.r2_1[l];
      var pR2 = this.s2_1[l];
      var inductionVariable_0 = 2;
      var last_0 = lh - 2 | 0;
      if (inductionVariable_0 < last_0)
        do {
          var y = inductionVariable_0;
          inductionVariable_0 = inductionVariable_0 + 1 | 0;
          var isBottom = y >= halfH;
          var rowOff = imul(y, lw);
          var inductionVariable_1 = 2;
          var last_1 = lw - 2 | 0;
          if (inductionVariable_1 < last_1)
            $l$loop: do {
              var x = inductionVariable_1;
              inductionVariable_1 = inductionVariable_1 + 1 | 0;
              var idx = rowOff + x | 0;
              var i0 = pBp[idx];
              var r0 = pR2[idx];
              var i1 = cBp[idx];
              var r1 = cR2[idx];
              var ampSq = i0 * i0 + r0 * r0;
              if (ampSq < 1.0E-5)
                continue $l$loop;
              var cross = i0 * r1 - r0 * i1;
              var dot = i0 * i1 + r0 * r1;
              // Inline function 'kotlin.math.atan2' call
              var dPhase = Math.atan2(cross, dot);
              var flow = -scaleFactor * dPhase;
              var weight = ampSq;
              regionFlowSum[0] = regionFlowSum[0] + weight * flow;
              regionWeightSum[0] = regionWeightSum[0] + weight;
              var qIdx = x < halfW && !isBottom ? 1 : x >= halfW && !isBottom ? 2 : x < halfW && isBottom ? 3 : 4;
              regionFlowSum[qIdx] = regionFlowSum[qIdx] + weight * flow;
              regionWeightSum[qIdx] = regionWeightSum[qIdx] + weight;
            }
             while (inductionVariable_1 < last_1);
        }
         while (inductionVariable_0 < last_0);
    }
     while (inductionVariable < last);
  var flows = new Float64Array(5);
  var inductionVariable_2 = 0;
  if (inductionVariable_2 < 5)
    do {
      var r = inductionVariable_2;
      inductionVariable_2 = inductionVariable_2 + 1 | 0;
      var tmp_0;
      if (regionWeightSum[r] > 1.0E-7) {
        tmp_0 = regionFlowSum[r] / regionWeightSum[r];
      } else {
        tmp_0 = 0.0;
      }
      flows[r] = tmp_0;
    }
     while (inductionVariable_2 < 5);
  var tmp_1 = this;
  // Inline function 'kotlin.math.abs' call
  var x_0 = flows[0];
  tmp_1.v2_1 = Math.abs(x_0) > 1.8;
  if (this.v2_1) {
    this.u2_1 = this.u2_1 + 1 | 0;
    var inductionVariable_3 = 0;
    if (inductionVariable_3 < 5)
      do {
        var r_0 = inductionVariable_3;
        inductionVariable_3 = inductionVariable_3 + 1 | 0;
        flows[r_0] = coerceIn(flows[r_0], -0.4, 0.4);
      }
       while (inductionVariable_3 < 5);
  }
  swapCurrentToPrev(this);
  this.t2_1 = this.t2_1 + 1 | 0;
  return this.i2_1.f3(timestampMs, flows);
};
protoOf(EulerianRespRateEngine).g3 = function (targetDurationSec) {
  var elapsed = this.i2_1.d3();
  var fps = this.i2_1.h3();
  var tmp0_elvis_lhs = this.i2_1.i3(30.0, targetDurationSec);
  var tmp;
  if (tmp0_elvis_lhs == null) {
    var tmp_0 = -20.0;
    var tmp_1 = SignalQualityLevel_POOR_getInstance();
    var tmp_2 = this.v2_1;
    var tmp_3 = VitalStatus_STABILIZING_getInstance();
    var tmp_4 = new Float32Array(0);
    var tmp_5 = new Float32Array(0);
    var tmp_6 = 0;
    // Inline function 'kotlin.arrayOfNulls' call
    var tmp_7 = Array(5);
    while (tmp_6 < 5) {
      tmp_7[tmp_6] = new Float32Array(0);
      tmp_6 = tmp_6 + 1 | 0;
    }
    return new RespRateEstimate(0.0, tmp_0, 0.0, tmp_1, fps, tmp_2, false, tmp_3, tmp_4, tmp_5, tmp_7);
  } else {
    tmp = tmp0_elvis_lhs;
  }
  var resampled = tmp;
  var fs = 30.0;
  var n = resampled.k3_1;
  var minSamples = numberToInt(8.0 * fs);
  if (n < minSamples) {
    var tmp_8 = 0;
    // Inline function 'kotlin.arrayOfNulls' call
    var tmp_9 = Array(5);
    while (tmp_8 < 5) {
      var tmp_10 = tmp_8;
      tmp_9[tmp_10] = SignalFilters_instance.o3(SignalFilters_instance.n3(resampled.j3_1[tmp_10]));
      tmp_8 = tmp_8 + 1 | 0;
    }
    var previewWaves = tmp_9;
    return new RespRateEstimate(0.0, -20.0, 0.0, SignalQualityLevel_POOR_getInstance(), resampled.m3_1, this.v2_1, false, VitalStatus_STABILIZING_getInstance(), new Float32Array(0), new Float32Array(0), previewWaves);
  }
  var tmp_11 = 0;
  // Inline function 'kotlin.arrayOfNulls' call
  var tmp_12 = Array(5);
  while (tmp_11 < 5) {
    tmp_12[tmp_11] = new Float64Array(n);
    tmp_11 = tmp_11 + 1 | 0;
  }
  var filteredRegions = tmp_12;
  var ensembledPower = null;
  var df = 1.0;
  var inductionVariable = 0;
  if (inductionVariable < 5)
    do {
      var r = inductionVariable;
      inductionVariable = inductionVariable + 1 | 0;
      var detrended = SignalFilters_instance.n3(resampled.j3_1[r]);
      var clamped = SignalFilters_instance.p3(detrended, 3.0, 15);
      var filtered = SignalFilters_instance.q3(clamped, fs, 0.1, 1.0);
      filteredRegions[r] = filtered;
      var p = SignalFilters_instance.r3(filtered, 4096);
      var existing = ensembledPower;
      if (existing == null) {
        // Inline function 'kotlin.collections.copyOf' call
        // Inline function 'kotlin.js.asDynamic' call
        ensembledPower = p.slice();
        var fftSize = imul(p.length - 1 | 0, 2);
        df = fs / fftSize;
      } else {
        var inductionVariable_0 = 0;
        var last = p.length - 1 | 0;
        if (inductionVariable_0 <= last)
          do {
            var k = inductionVariable_0;
            inductionVariable_0 = inductionVariable_0 + 1 | 0;
            existing[k] = existing[k] + p[k];
          }
           while (inductionVariable_0 <= last);
      }
    }
     while (inductionVariable < 5);
  var ensPwr = ensureNotNull(ensembledPower);
  var fullStd = SignalFilters_instance.w2(filteredRegions[0]);
  var tmp_13 = 0;
  // Inline function 'kotlin.arrayOfNulls' call
  var tmp_14 = Array(5);
  while (tmp_13 < 5) {
    var tmp_15 = tmp_13;
    tmp_14[tmp_15] = SignalFilters_instance.o3(filteredRegions[tmp_15]);
    tmp_13 = tmp_13 + 1 | 0;
  }
  var previewWaves_0 = tmp_14;
  if (fullStd < 1.0E-5) {
    return new RespRateEstimate(0.0, -20.0, 0.0, SignalQualityLevel_POOR_getInstance(), resampled.m3_1, this.v2_1, false, VitalStatus_LOW_QUALITY_getInstance(), new Float32Array(0), new Float32Array(0), previewWaves_0);
  }
  // Inline function 'kotlin.math.max' call
  var b = numberToInt(0.1 / df);
  var kMin = Math.max(1, b);
  var tmp0 = ensPwr.length - 1 | 0;
  // Inline function 'kotlin.math.min' call
  var b_0 = numberToInt(1.0 / df);
  var kMax = Math.min(tmp0, b_0);
  var bestBin = kMin;
  var bestVal = -1.0;
  var inductionVariable_1 = kMin;
  if (inductionVariable_1 <= kMax)
    do {
      var k_0 = inductionVariable_1;
      inductionVariable_1 = inductionVariable_1 + 1 | 0;
      if (ensPwr[k_0] > bestVal) {
        bestVal = ensPwr[k_0];
        bestBin = k_0;
      }
    }
     while (!(k_0 === kMax));
  var peakHz = coerceIn(SignalFilters_instance.s3(ensPwr, bestBin, df), 0.1, 1.0);
  var fftBrPerMin = peakHz * 60.0;
  var snrRes = SignalFilters_instance.t3(ensPwr, df, peakHz, 0.1, 1.0, 0.06, false);
  var finalRr = fftBrPerMin;
  var usedZc = false;
  if (snrRes.u3_1 < -4.0) {
    var zcRr = estimateZeroCrossingRr(this, filteredRegions[0], fs);
    var tmp_16;
    if (!(zcRr == null)) {
      tmp_16 = 6.0 <= zcRr ? zcRr <= 60.0 : false;
    } else {
      tmp_16 = false;
    }
    if (tmp_16) {
      finalRr = zcRr;
      usedZc = true;
    }
  }
  var _destruct__k2r9zo = SignalFilters_instance.w3(ensPwr, df, 0.1, 1.0);
  var specHz = _destruct__k2r9zo.e2();
  var specPwr = _destruct__k2r9zo.f2();
  var tmp_17;
  var tmp_18 = this.u2_1;
  // Inline function 'kotlin.math.max' call
  var b_1 = this.t2_1 / 8 | 0;
  if (tmp_18 > Math.max(3, b_1)) {
    tmp_17 = 0.75;
  } else {
    tmp_17 = 1.0;
  }
  var rigidPenalty = tmp_17;
  var sqi = coerceIn(snrRes.v3_1 * rigidPenalty, 0.0, 1.0);
  var status = sqi < 0.25 && elapsed >= 12.0 ? VitalStatus_LOW_QUALITY_getInstance() : elapsed >= targetDurationSec ? VitalStatus_COMPLETE_getInstance() : VitalStatus_MEASURING_getInstance();
  return new RespRateEstimate(finalRr, snrRes.u3_1, sqi, qualityFromSqi(sqi), resampled.m3_1, this.v2_1, usedZc, status, specHz, specPwr, previewWaves_0);
};
function weightedPpgChannel($this, rgb) {
  var r = rgb[0];
  var g = rgb[1];
  var tmp;
  if (r >= 253.0 && g < 245.0) {
    tmp = -(0.2 * r + 0.8 * g);
  } else {
    tmp = -(0.67 * r + 0.33 * g);
  }
  return tmp;
}
function PpgHeartRateEngine() {
  this.x3_1 = new TimeSeriesResampler(8, 45.0);
  this.y3_1 = false;
  this.z3_1 = 0;
  this.a4_1 = 0;
}
protoOf(PpgHeartRateEngine).x2 = function () {
  this.x3_1.j1();
  this.y3_1 = false;
  this.z3_1 = 0;
  this.a4_1 = 0;
};
protoOf(PpgHeartRateEngine).d3 = function () {
  return this.x3_1.d3();
};
protoOf(PpgHeartRateEngine).b4 = function (timestampMs, fullRgb, leftRgb, rightRgb, topRgb, bottomRgb) {
  var r = fullRgb[0];
  var g = fullRgb[1];
  var b = fullRgb[2];
  this.a4_1 = this.a4_1 + 1 | 0;
  var notClippedAll = !(r > 253.5 && g > 253.5 && b > 253.5);
  var fingerDominantRed = r > 35.0 && (r > 1.18 * b || r > 1.18 * g) && notClippedAll;
  this.y3_1 = fingerDominantRed;
  if (!fingerDominantRed) {
    return false;
  }
  // Inline function 'kotlin.doubleArrayOf' call
  var vals = new Float64Array([weightedPpgChannel(this, fullRgb), weightedPpgChannel(this, leftRgb), weightedPpgChannel(this, rightRgb), weightedPpgChannel(this, topRgb), weightedPpgChannel(this, bottomRgb), r, g, b]);
  var added = this.x3_1.f3(timestampMs, vals);
  if (added) {
    this.z3_1 = this.z3_1 + 1 | 0;
  }
  return added;
};
protoOf(PpgHeartRateEngine).g3 = function (targetDurationSec) {
  var elapsed = this.x3_1.d3();
  var fps = this.x3_1.h3();
  if (!this.y3_1 && this.z3_1 < 30) {
    return new HeartRateEstimate(0.0, -20.0, 0.0, SignalQualityLevel_POOR_getInstance(), fps, false, 0, VitalStatus_WAITING_CONTACT_getInstance(), new Float32Array(0), new Float32Array(0), new Float32Array(0));
  }
  var tmp0_elvis_lhs = this.x3_1.i3(30.0, targetDurationSec);
  var tmp;
  if (tmp0_elvis_lhs == null) {
    return new HeartRateEstimate(0.0, -20.0, 0.0, SignalQualityLevel_POOR_getInstance(), fps, this.y3_1, 0, VitalStatus_STABILIZING_getInstance(), new Float32Array(0), new Float32Array(0), new Float32Array(0));
  } else {
    tmp = tmp0_elvis_lhs;
  }
  var resampled = tmp;
  var fs = 30.0;
  var minSamplesForEstimate = numberToInt(6.0 * fs);
  if (resampled.k3_1 < minSamplesForEstimate) {
    var previewWave = SignalFilters_instance.o3(SignalFilters_instance.n3(resampled.j3_1[0]));
    return new HeartRateEstimate(0.0, -20.0, 0.0, SignalQualityLevel_POOR_getInstance(), resampled.m3_1, this.y3_1, 0, VitalStatus_STABILIZING_getInstance(), new Float32Array(0), new Float32Array(0), previewWave);
  }
  var bestRoiIdx = 0;
  var bestSnrDb = -Infinity;
  var bestBpm = 0.0;
  var bestSqi = 0.0;
  var bestFiltered = new Float64Array(0);
  var bestPower = new Float64Array(0);
  var bestDf = 1.0;
  var inductionVariable = 0;
  if (inductionVariable < 5)
    $l$loop: do {
      var roiIdx = inductionVariable;
      inductionVariable = inductionVariable + 1 | 0;
      var raw = resampled.j3_1[roiIdx];
      var detrended = SignalFilters_instance.n3(raw);
      var clamped = SignalFilters_instance.p3(detrended, 3.0, 15);
      var filtered = SignalFilters_instance.q3(clamped, fs, 0.5, 6.0);
      if (SignalFilters_instance.w2(filtered) < 1.0E-6)
        continue $l$loop;
      var power = SignalFilters_instance.r3(filtered, 4096);
      var fftSize = imul(power.length - 1 | 0, 2);
      var df = fs / fftSize;
      // Inline function 'kotlin.math.max' call
      var b = numberToInt(0.6666666666666666 / df);
      var kMin = Math.max(1, b);
      var tmp0 = power.length - 1 | 0;
      // Inline function 'kotlin.math.min' call
      var b_0 = numberToInt(3.5 / df);
      var kMax = Math.min(tmp0, b_0);
      var tmp0_0 = power.length - 1 | 0;
      // Inline function 'kotlin.math.min' call
      var b_1 = numberToInt(6.0 / df);
      var kBandMax = Math.min(tmp0_0, b_1);
      var maxSingleFundPower = 1.0E-18;
      var inductionVariable_0 = kMin;
      if (inductionVariable_0 <= kMax)
        do {
          var k = inductionVariable_0;
          inductionVariable_0 = inductionVariable_0 + 1 | 0;
          if (power[k] > maxSingleFundPower)
            maxSingleFundPower = power[k];
        }
         while (!(k === kMax));
      var bestBin = kMin;
      var bestHarmScore = -1.0;
      var inductionVariable_1 = kMin;
      if (inductionVariable_1 <= kMax)
        $l$loop_0: do {
          var k_0 = inductionVariable_1;
          inductionVariable_1 = inductionVariable_1 + 1 | 0;
          if (power[k_0] < 0.3 * maxSingleFundPower)
            continue $l$loop_0;
          var k2 = imul(2, k_0);
          var k3 = imul(3, k_0);
          var h2 = k2 <= kBandMax ? 0.5 * power[k2] : 0.0;
          var h3 = k3 <= kBandMax ? 0.25 * power[k3] : 0.0;
          var score = power[k_0] + h2 + h3;
          if (score > bestHarmScore) {
            bestHarmScore = score;
            bestBin = k_0;
          }
        }
         while (!(k_0 === kMax));
      var peakHz = coerceIn(SignalFilters_instance.s3(power, bestBin, df), 0.6666666666666666, 3.5);
      var snrRes = SignalFilters_instance.t3(power, df, peakHz, 0.5, 6.0, 0.14, true);
      if (snrRes.u3_1 > bestSnrDb) {
        bestSnrDb = snrRes.u3_1;
        bestRoiIdx = roiIdx;
        bestBpm = peakHz * 60.0;
        bestSqi = snrRes.v3_1;
        bestFiltered = filtered;
        bestPower = power;
        bestDf = df;
      }
    }
     while (inductionVariable < 5);
  // Inline function 'kotlin.collections.isEmpty' call
  if (bestPower.length === 0) {
    return new HeartRateEstimate(0.0, -20.0, 0.0, SignalQualityLevel_POOR_getInstance(), resampled.m3_1, this.y3_1, 0, VitalStatus_LOW_QUALITY_getInstance(), new Float32Array(0), new Float32Array(0), new Float32Array(0));
  }
  var _destruct__k2r9zo = SignalFilters_instance.w3(bestPower, bestDf, 0.6666666666666666, 3.5);
  var specHz = _destruct__k2r9zo.e2();
  var specPwr = _destruct__k2r9zo.f2();
  var status = !this.y3_1 ? VitalStatus_WAITING_CONTACT_getInstance() : bestSnrDb < 0.0 && elapsed >= 10.0 ? VitalStatus_LOW_QUALITY_getInstance() : elapsed >= targetDurationSec ? VitalStatus_COMPLETE_getInstance() : VitalStatus_MEASURING_getInstance();
  return new HeartRateEstimate(bestBpm, bestSnrDb, bestSqi, qualityFromSqi(bestSqi), resampled.m3_1, this.y3_1, bestRoiIdx, status, specHz, specPwr, SignalFilters_instance.o3(bestFiltered));
};
function computePosSignal($this, r, g, b, windowLen) {
  var n = r.length;
  var h = new Float64Array(n);
  // Inline function 'kotlin.math.min' call
  var wLen = Math.min(windowLen, n);
  if (wLen < 4)
    return new Float64Array(n);
  var rn = new Float64Array(wLen);
  var gn = new Float64Array(wLen);
  var bn = new Float64Array(wLen);
  var s1 = new Float64Array(wLen);
  var s2 = new Float64Array(wLen);
  var inductionVariable = 0;
  var last = n - wLen | 0;
  if (inductionVariable <= last)
    do {
      var t = inductionVariable;
      inductionVariable = inductionVariable + 1 | 0;
      var end = t + wLen | 0;
      // Inline function 'kotlin.math.max' call
      var a = SignalFilters_instance.c4(r, t, end);
      var mr = Math.max(a, 1.0E-6);
      // Inline function 'kotlin.math.max' call
      var a_0 = SignalFilters_instance.c4(g, t, end);
      var mg = Math.max(a_0, 1.0E-6);
      // Inline function 'kotlin.math.max' call
      var a_1 = SignalFilters_instance.c4(b, t, end);
      var mb = Math.max(a_1, 1.0E-6);
      var inductionVariable_0 = 0;
      if (inductionVariable_0 < wLen)
        do {
          var i = inductionVariable_0;
          inductionVariable_0 = inductionVariable_0 + 1 | 0;
          var rVal = r[t + i | 0] / mr;
          var gVal = g[t + i | 0] / mg;
          var bVal = b[t + i | 0] / mb;
          rn[i] = rVal;
          gn[i] = gVal;
          bn[i] = bVal;
          s1[i] = gVal - bVal;
          s2[i] = gVal + bVal - 2.0 * rVal;
        }
         while (inductionVariable_0 < wLen);
      var std1 = SignalFilters_instance.w2(s1);
      // Inline function 'kotlin.math.max' call
      var a_2 = SignalFilters_instance.w2(s2);
      var std2 = Math.max(a_2, 1.0E-6);
      var alpha = std1 / std2;
      var meanP = 0.0;
      var inductionVariable_1 = 0;
      if (inductionVariable_1 < wLen)
        do {
          var i_0 = inductionVariable_1;
          inductionVariable_1 = inductionVariable_1 + 1 | 0;
          meanP = meanP + (s1[i_0] + alpha * s2[i_0]);
        }
         while (inductionVariable_1 < wLen);
      meanP = meanP / wLen;
      var inductionVariable_2 = 0;
      if (inductionVariable_2 < wLen)
        do {
          var i_1 = inductionVariable_2;
          inductionVariable_2 = inductionVariable_2 + 1 | 0;
          var _index_0__fvwizt = t + i_1 | 0;
          h[_index_0__fvwizt] = h[_index_0__fvwizt] + (s1[i_1] + alpha * s2[i_1] - meanP);
        }
         while (inductionVariable_2 < wLen);
    }
     while (!(t === last));
  return h;
}
function computeChromSignal($this, r, g, b, fs) {
  var n = r.length;
  // Inline function 'kotlin.math.max' call
  var a = SignalFilters_instance.d4(r);
  var mr = Math.max(a, 1.0E-6);
  // Inline function 'kotlin.math.max' call
  var a_0 = SignalFilters_instance.d4(g);
  var mg = Math.max(a_0, 1.0E-6);
  // Inline function 'kotlin.math.max' call
  var a_1 = SignalFilters_instance.d4(b);
  var mb = Math.max(a_1, 1.0E-6);
  var xs = new Float64Array(n);
  var ys = new Float64Array(n);
  var inductionVariable = 0;
  if (inductionVariable < n)
    do {
      var i = inductionVariable;
      inductionVariable = inductionVariable + 1 | 0;
      var rn = r[i] / mr;
      var gn = g[i] / mg;
      var bn = b[i] / mb;
      xs[i] = 3.0 * rn - 2.0 * gn;
      ys[i] = 1.5 * rn + gn - 1.5 * bn;
    }
     while (inductionVariable < n);
  var xf = SignalFilters_instance.q3(SignalFilters_instance.n3(xs), fs, 0.6666666666666666, 3.5);
  var yf = SignalFilters_instance.q3(SignalFilters_instance.n3(ys), fs, 0.6666666666666666, 3.5);
  var tmp = SignalFilters_instance.w2(xf);
  // Inline function 'kotlin.math.max' call
  var a_2 = SignalFilters_instance.w2(yf);
  var alpha = tmp / Math.max(a_2, 1.0E-6);
  var tmp_0 = 0;
  var tmp_1 = new Float64Array(n);
  while (tmp_0 < n) {
    var tmp_2 = tmp_0;
    tmp_1[tmp_2] = xf[tmp_2] - alpha * yf[tmp_2];
    tmp_0 = tmp_0 + 1 | 0;
  }
  var out = tmp_1;
  return SignalFilters_instance.e4(out);
}
function RppgHeartRateEngine() {
  this.f4_1 = new TimeSeriesResampler(3, 45.0);
  this.g4_1 = false;
  this.h4_1 = 0;
}
protoOf(RppgHeartRateEngine).x2 = function () {
  this.f4_1.j1();
  this.g4_1 = false;
  this.h4_1 = 0;
};
protoOf(RppgHeartRateEngine).d3 = function () {
  return this.f4_1.d3();
};
protoOf(RppgHeartRateEngine).i4 = function (timestampMs, r, g, b) {
  var skinValid = r > 18.0 && g > 14.0 && b > 8.0 && !(r > 253.0 && g > 253.0 && b > 253.0);
  this.g4_1 = skinValid;
  if (!skinValid)
    return false;
  this.h4_1 = this.h4_1 + 1 | 0;
  // Inline function 'kotlin.doubleArrayOf' call
  var tmp$ret$0 = new Float64Array([r, g, b]);
  return this.f4_1.f3(timestampMs, tmp$ret$0);
};
protoOf(RppgHeartRateEngine).g3 = function (targetDurationSec) {
  var elapsed = this.f4_1.d3();
  var fps = this.f4_1.h3();
  var tmp0_elvis_lhs = this.f4_1.i3(30.0, targetDurationSec);
  var tmp;
  if (tmp0_elvis_lhs == null) {
    return new HeartRateEstimate(0.0, -20.0, 0.0, SignalQualityLevel_POOR_getInstance(), fps, this.g4_1, 0, this.g4_1 ? VitalStatus_STABILIZING_getInstance() : VitalStatus_WAITING_CONTACT_getInstance(), new Float32Array(0), new Float32Array(0), new Float32Array(0));
  } else {
    tmp = tmp0_elvis_lhs;
  }
  var resampled = tmp;
  var fs = 30.0;
  var n = resampled.k3_1;
  if (n < numberToInt(6.0 * fs)) {
    return new HeartRateEstimate(0.0, -20.0, 0.0, SignalQualityLevel_POOR_getInstance(), resampled.m3_1, this.g4_1, 0, VitalStatus_STABILIZING_getInstance(), new Float32Array(0), new Float32Array(0), SignalFilters_instance.o3(SignalFilters_instance.n3(resampled.j3_1[1])));
  }
  var r = resampled.j3_1[0];
  var g = resampled.j3_1[1];
  var b = resampled.j3_1[2];
  var posRaw = computePosSignal(this, r, g, b, 48);
  var posClamped = SignalFilters_instance.p3(SignalFilters_instance.n3(posRaw), 3.0, 15);
  var posFiltered = SignalFilters_instance.q3(posClamped, fs, 0.6666666666666666, 3.5);
  var chromFiltered = computeChromSignal(this, r, g, b, fs);
  var posPower = SignalFilters_instance.r3(posFiltered, 4096);
  var chromPower = SignalFilters_instance.r3(chromFiltered, 4096);
  var fftSize = imul(posPower.length - 1 | 0, 2);
  var df = fs / fftSize;
  // Inline function 'kotlin.math.max' call
  var b_0 = numberToInt(0.6666666666666666 / df);
  var kMin = Math.max(1, b_0);
  var tmp0 = posPower.length - 1 | 0;
  // Inline function 'kotlin.math.min' call
  var b_1 = numberToInt(3.5 / df);
  var kMax = Math.min(tmp0, b_1);
  var posPeakBin = kMin;
  var posMax = -1.0;
  var chromPeakBin = kMin;
  var chromMax = -1.0;
  var inductionVariable = kMin;
  if (inductionVariable <= kMax)
    do {
      var k = inductionVariable;
      inductionVariable = inductionVariable + 1 | 0;
      if (posPower[k] > posMax) {
        posMax = posPower[k];
        posPeakBin = k;
      }
      if (chromPower[k] > chromMax) {
        chromMax = chromPower[k];
        chromPeakBin = k;
      }
    }
     while (!(k === kMax));
  var posHz = coerceIn(SignalFilters_instance.s3(posPower, posPeakBin, df), 0.6666666666666666, 3.5);
  var chromHz = coerceIn(SignalFilters_instance.s3(chromPower, chromPeakBin, df), 0.6666666666666666, 3.5);
  var posBpm = posHz * 60.0;
  var chromBpm = chromHz * 60.0;
  var snrRes = SignalFilters_instance.t3(posPower, df, posHz, 0.6666666666666666, 3.5, 0.14, true);
  var tmp_0;
  // Inline function 'kotlin.math.abs' call
  var x = posBpm - chromBpm;
  if (Math.abs(x) <= 8.0) {
    tmp_0 = 1.0;
  } else {
    tmp_0 = 0.65;
  }
  var agreementFactor = tmp_0;
  var adjSqi = coerceIn(snrRes.v3_1 * agreementFactor, 0.0, 1.0);
  var _destruct__k2r9zo = SignalFilters_instance.w3(posPower, df, 0.6666666666666666, 3.5);
  var specHz = _destruct__k2r9zo.e2();
  var specPwr = _destruct__k2r9zo.f2();
  var status = !this.g4_1 ? VitalStatus_WAITING_CONTACT_getInstance() : adjSqi < 0.28 && elapsed >= 10.0 ? VitalStatus_LOW_QUALITY_getInstance() : elapsed >= targetDurationSec ? VitalStatus_COMPLETE_getInstance() : VitalStatus_MEASURING_getInstance();
  return new HeartRateEstimate(posBpm, snrRes.u3_1, adjSqi, qualityFromSqi(adjSqi), resampled.m3_1, this.g4_1, 0, status, specHz, specPwr, SignalFilters_instance.o3(posFiltered));
};
function Biquad(b0, b1, b2, a1, a2) {
  this.j4_1 = b0;
  this.k4_1 = b1;
  this.l4_1 = b2;
  this.m4_1 = a1;
  this.n4_1 = a2;
}
protoOf(Biquad).o4 = function (x) {
  var y = new Float64Array(x.length);
  var z1 = 0.0;
  var z2 = 0.0;
  var inductionVariable = 0;
  var last = x.length - 1 | 0;
  if (inductionVariable <= last)
    do {
      var i = inductionVariable;
      inductionVariable = inductionVariable + 1 | 0;
      var xi = x[i];
      var yi = this.j4_1 * xi + z1;
      z1 = this.k4_1 * xi - this.m4_1 * yi + z2;
      z2 = this.l4_1 * xi - this.n4_1 * yi;
      y[i] = yi;
    }
     while (inductionVariable <= last);
  return y;
};
function designButterworthLowPass($this, fs, cutoffHz) {
  var fc = coerceIn(cutoffHz, 0.01, fs * 0.45);
  // Inline function 'kotlin.math.tan' call
  var x = 3.141592653589793 * fc / fs;
  var k = Math.tan(x);
  // Inline function 'kotlin.math.sqrt' call
  var norm = 1.0 / (1.0 + Math.sqrt(2.0) * k + k * k);
  var b0 = k * k * norm;
  var b1 = 2.0 * b0;
  var b2 = b0;
  var a1 = 2.0 * (k * k - 1.0) * norm;
  // Inline function 'kotlin.math.sqrt' call
  var a2 = (1.0 - Math.sqrt(2.0) * k + k * k) * norm;
  return new Biquad(b0, b1, b2, a1, a2);
}
function designButterworthHighPass($this, fs, cutoffHz) {
  var fc = coerceIn(cutoffHz, 0.005, fs * 0.42);
  // Inline function 'kotlin.math.tan' call
  var x = 3.141592653589793 * fc / fs;
  var k = Math.tan(x);
  // Inline function 'kotlin.math.sqrt' call
  var norm = 1.0 / (1.0 + Math.sqrt(2.0) * k + k * k);
  var b0 = norm;
  var b1 = -2.0 * norm;
  var b2 = norm;
  var a1 = 2.0 * (k * k - 1.0) * norm;
  // Inline function 'kotlin.math.sqrt' call
  var a2 = (1.0 - Math.sqrt(2.0) * k + k * k) * norm;
  return new Biquad(b0, b1, b2, a1, a2);
}
function SnrResult(snrDb, sqi) {
  this.u3_1 = snrDb;
  this.v3_1 = sqi;
}
protoOf(SnrResult).toString = function () {
  return 'SnrResult(snrDb=' + this.u3_1 + ', sqi=' + this.v3_1 + ')';
};
function SignalFilters() {
}
protoOf(SignalFilters).n3 = function (x) {
  var n = x.length;
  var out = new Float64Array(n);
  if (n < 2)
    return out;
  var meanT = (n - 1 | 0) * 0.5;
  var meanX = 0.0;
  var inductionVariable = 0;
  if (inductionVariable < n)
    do {
      var i = inductionVariable;
      inductionVariable = inductionVariable + 1 | 0;
      meanX = meanX + x[i];
    }
     while (inductionVariable < n);
  meanX = meanX / n;
  var num = 0.0;
  var den = 0.0;
  var inductionVariable_0 = 0;
  if (inductionVariable_0 < n)
    do {
      var i_0 = inductionVariable_0;
      inductionVariable_0 = inductionVariable_0 + 1 | 0;
      var dt = i_0 - meanT;
      num = num + dt * (x[i_0] - meanX);
      den = den + dt * dt;
    }
     while (inductionVariable_0 < n);
  var slope = den > 1.0E-12 ? num / den : 0.0;
  var intercept = meanX - slope * meanT;
  var inductionVariable_1 = 0;
  if (inductionVariable_1 < n)
    do {
      var i_1 = inductionVariable_1;
      inductionVariable_1 = inductionVariable_1 + 1 | 0;
      out[i_1] = x[i_1] - (intercept + slope * i_1);
    }
     while (inductionVariable_1 < n);
  return out;
};
protoOf(SignalFilters).p3 = function (x, multiplier, maWindow) {
  var n = x.length;
  if (n < 4) {
    // Inline function 'kotlin.collections.copyOf' call
    // Inline function 'kotlin.js.asDynamic' call
    return x.slice();
  }
  var diffs = new Float64Array(n);
  var absDiffs = new Float64Array(n);
  var nonZeroSum = 0.0;
  var inductionVariable = 1;
  if (inductionVariable < n)
    do {
      var i = inductionVariable;
      inductionVariable = inductionVariable + 1 | 0;
      var d = x[i] - x[i - 1 | 0];
      diffs[i] = d;
      // Inline function 'kotlin.math.abs' call
      var ad = Math.abs(d);
      absDiffs[i] = ad;
      nonZeroSum = nonZeroSum + ad;
    }
     while (inductionVariable < n);
  // Inline function 'kotlin.math.max' call
  var a = nonZeroSum / (n - 1 | 0);
  var globalMeanAbsDiff = Math.max(a, 1.0E-9);
  // Inline function 'kotlin.math.max' call
  var b = maWindow / 2 | 0;
  var halfWin = Math.max(1, b);
  var out = new Float64Array(n);
  out[0] = x[0];
  var inductionVariable_0 = 1;
  if (inductionVariable_0 < n)
    do {
      var i_0 = inductionVariable_0;
      inductionVariable_0 = inductionVariable_0 + 1 | 0;
      // Inline function 'kotlin.math.max' call
      var b_0 = i_0 - halfWin | 0;
      var lo = Math.max(1, b_0);
      var tmp0 = n - 1 | 0;
      // Inline function 'kotlin.math.min' call
      var b_1 = i_0 + halfWin | 0;
      var hi = Math.min(tmp0, b_1);
      var sum = 0.0;
      var cnt = 0;
      var inductionVariable_1 = lo;
      if (inductionVariable_1 <= hi)
        do {
          var j = inductionVariable_1;
          inductionVariable_1 = inductionVariable_1 + 1 | 0;
          if (!(j === i_0)) {
            sum = sum + absDiffs[j];
            cnt = cnt + 1 | 0;
          }
        }
         while (!(j === hi));
      var tmp;
      if (cnt > 0) {
        var tmp0_0 = sum / cnt;
        // Inline function 'kotlin.math.max' call
        var b_2 = globalMeanAbsDiff * 0.25;
        tmp = Math.max(tmp0_0, b_2);
      } else {
        tmp = globalMeanAbsDiff;
      }
      var localMa = tmp;
      var maxAllowed = multiplier * localMa;
      var clampedDiff = coerceIn(diffs[i_0], -maxAllowed, maxAllowed);
      out[i_0] = out[i_0 - 1 | 0] + clampedDiff;
    }
     while (inductionVariable_0 < n);
  return this.n3(out);
};
protoOf(SignalFilters).e4 = function (x, multiplier, maWindow, $super) {
  multiplier = multiplier === VOID ? 3.0 : multiplier;
  maWindow = maWindow === VOID ? 15 : maWindow;
  return $super === VOID ? this.p3(x, multiplier, maWindow) : $super.p3.call(this, x, multiplier, maWindow);
};
protoOf(SignalFilters).q3 = function (x, fs, lowHz, highHz) {
  var n = x.length;
  if (n < 12)
    return this.n3(x);
  var lpf = designButterworthLowPass(this, fs, highHz);
  var hpf = designButterworthHighPass(this, fs, lowHz);
  var tmp0 = n - 1 | 0;
  var tmp = 2.5 * fs;
  // Inline function 'kotlin.math.max' call
  var tmp$ret$0 = Math.max(lowHz, 0.05);
  // Inline function 'kotlin.math.min' call
  var b = coerceIn_0(numberToInt(tmp / tmp$ret$0), 12, 90);
  var padLen = Math.min(tmp0, b);
  var paddedLen = n + imul(2, padLen) | 0;
  var padded = new Float64Array(paddedLen);
  var xFirst = x[0];
  var xLast = x[n - 1 | 0];
  var inductionVariable = 0;
  if (inductionVariable < padLen)
    do {
      var i = inductionVariable;
      inductionVariable = inductionVariable + 1 | 0;
      padded[i] = 2.0 * xFirst - x[padLen - i | 0];
    }
     while (inductionVariable < padLen);
  var inductionVariable_0 = 0;
  if (inductionVariable_0 < n)
    do {
      var i_0 = inductionVariable_0;
      inductionVariable_0 = inductionVariable_0 + 1 | 0;
      padded[padLen + i_0 | 0] = x[i_0];
    }
     while (inductionVariable_0 < n);
  var inductionVariable_1 = 0;
  if (inductionVariable_1 < padLen)
    do {
      var i_1 = inductionVariable_1;
      inductionVariable_1 = inductionVariable_1 + 1 | 0;
      padded[(padLen + n | 0) + i_1 | 0] = 2.0 * xLast - x[(n - 2 | 0) - i_1 | 0];
    }
     while (inductionVariable_1 < padLen);
  var fwd = lpf.o4(hpf.o4(padded));
  var tmp_0 = 0;
  var tmp_1 = new Float64Array(paddedLen);
  while (tmp_0 < paddedLen) {
    var tmp_2 = tmp_0;
    tmp_1[tmp_2] = fwd[(paddedLen - 1 | 0) - tmp_2 | 0];
    tmp_0 = tmp_0 + 1 | 0;
  }
  var revIn = tmp_1;
  var revOut = lpf.o4(hpf.o4(revIn));
  var out = new Float64Array(n);
  var inductionVariable_2 = 0;
  if (inductionVariable_2 < n)
    do {
      var i_2 = inductionVariable_2;
      inductionVariable_2 = inductionVariable_2 + 1 | 0;
      out[i_2] = revOut[(paddedLen - 1 | 0) - (padLen + i_2 | 0) | 0];
    }
     while (inductionVariable_2 < n);
  return out;
};
protoOf(SignalFilters).p4 = function (n) {
  var p = 1;
  while (p < n)
    p = p << 1;
  return p;
};
protoOf(SignalFilters).r3 = function (x, minFftSize) {
  var n = x.length;
  // Inline function 'kotlin.math.max' call
  var b = this.p4(n);
  var fftSize = Math.max(minFftSize, b);
  var re = new Float64Array(fftSize);
  var im = new Float64Array(fftSize);
  if (n > 1) {
    var denom = n - 1 | 0;
    var inductionVariable = 0;
    if (inductionVariable < n)
      do {
        var i = inductionVariable;
        inductionVariable = inductionVariable + 1 | 0;
        // Inline function 'kotlin.math.cos' call
        var x_0 = 2.0 * 3.141592653589793 * i / denom;
        var w = 0.5 * (1.0 - Math.cos(x_0));
        re[i] = x[i] * w;
      }
       while (inductionVariable < n);
  } else if (n === 1) {
    re[0] = x[0];
  }
  this.q4(re, im);
  var half = fftSize / 2 | 0;
  var power = new Float64Array(half + 1 | 0);
  // Inline function 'kotlin.math.max' call
  var scale = 1.0 / Math.max(1, n);
  var inductionVariable_0 = 0;
  if (inductionVariable_0 <= half)
    do {
      var k = inductionVariable_0;
      inductionVariable_0 = inductionVariable_0 + 1 | 0;
      var mag2 = (re[k] * re[k] + im[k] * im[k]) * scale * scale;
      power[k] = k === 0 || k === half ? mag2 : 2.0 * mag2;
    }
     while (!(k === half));
  return power;
};
protoOf(SignalFilters).q4 = function (re, im) {
  var n = re.length;
  var j = 0;
  var inductionVariable = 1;
  if (inductionVariable < n)
    do {
      var i = inductionVariable;
      inductionVariable = inductionVariable + 1 | 0;
      var bit = n >> 1;
      while (!((j & bit) === 0)) {
        j = j ^ bit;
        bit = bit >> 1;
      }
      j = j ^ bit;
      if (i < j) {
        var tr = re[i];
        re[i] = re[j];
        re[j] = tr;
        var ti = im[i];
        im[i] = im[j];
        im[j] = ti;
      }
    }
     while (inductionVariable < n);
  var len = 2;
  while (len <= n) {
    var halfLen = len >> 1;
    var ang = -2.0 * 3.141592653589793 / len;
    // Inline function 'kotlin.math.cos' call
    var wLenRe = Math.cos(ang);
    // Inline function 'kotlin.math.sin' call
    var wLenIm = Math.sin(ang);
    var i_0 = 0;
    while (i_0 < n) {
      var wRe = 1.0;
      var wIm = 0.0;
      var inductionVariable_0 = 0;
      if (inductionVariable_0 < halfLen)
        do {
          var k = inductionVariable_0;
          inductionVariable_0 = inductionVariable_0 + 1 | 0;
          var uRe = re[i_0 + k | 0];
          var uIm = im[i_0 + k | 0];
          var vRe = re[(i_0 + k | 0) + halfLen | 0] * wRe - im[(i_0 + k | 0) + halfLen | 0] * wIm;
          var vIm = re[(i_0 + k | 0) + halfLen | 0] * wIm + im[(i_0 + k | 0) + halfLen | 0] * wRe;
          re[i_0 + k | 0] = uRe + vRe;
          im[i_0 + k | 0] = uIm + vIm;
          re[(i_0 + k | 0) + halfLen | 0] = uRe - vRe;
          im[(i_0 + k | 0) + halfLen | 0] = uIm - vIm;
          var nextRe = wRe * wLenRe - wIm * wLenIm;
          wIm = wRe * wLenIm + wIm * wLenRe;
          wRe = nextRe;
        }
         while (inductionVariable_0 < halfLen);
      i_0 = i_0 + len | 0;
    }
    len = len << 1;
  }
};
protoOf(SignalFilters).s3 = function (power, binIdx, df) {
  if (binIdx <= 0 || binIdx >= (power.length - 1 | 0))
    return binIdx * df;
  // Inline function 'kotlin.math.max' call
  var a = power[binIdx - 1 | 0];
  // Inline function 'kotlin.math.ln' call
  var x = Math.max(a, 1.0E-18);
  var a_0 = Math.log(x);
  // Inline function 'kotlin.math.max' call
  var a_1 = power[binIdx];
  // Inline function 'kotlin.math.ln' call
  var x_0 = Math.max(a_1, 1.0E-18);
  var b = Math.log(x_0);
  // Inline function 'kotlin.math.max' call
  var a_2 = power[binIdx + 1 | 0];
  // Inline function 'kotlin.math.ln' call
  var x_1 = Math.max(a_2, 1.0E-18);
  var c = Math.log(x_1);
  var denom = a_0 - 2.0 * b + c;
  var tmp;
  // Inline function 'kotlin.math.abs' call
  if (Math.abs(denom) > 1.0E-12) {
    tmp = coerceIn(0.5 * (a_0 - c) / denom, -0.5, 0.5);
  } else {
    tmp = 0.0;
  }
  var delta = tmp;
  return (binIdx + delta) * df;
};
protoOf(SignalFilters).t3 = function (power, df, peakHz, bandMinHz, bandMaxHz, halfWidthHz, includeHarmonic2) {
  var sigPower = 0.0;
  var noisePower = 0.0;
  // Inline function 'kotlin.math.max' call
  var b = numberToInt(bandMinHz / df);
  var kMin = Math.max(1, b);
  var tmp0 = power.length - 1 | 0;
  // Inline function 'kotlin.math.min' call
  var b_0 = numberToInt(bandMaxHz / df);
  var kMax = Math.min(tmp0, b_0);
  var inductionVariable = kMin;
  if (inductionVariable <= kMax)
    do {
      var k = inductionVariable;
      inductionVariable = inductionVariable + 1 | 0;
      var f = k * df;
      // Inline function 'kotlin.math.abs' call
      var x = f - peakHz;
      var inFund = Math.abs(x) <= halfWidthHz;
      var tmp;
      if (includeHarmonic2) {
        // Inline function 'kotlin.math.abs' call
        var x_0 = f - 2.0 * peakHz;
        tmp = Math.abs(x_0) <= halfWidthHz;
      } else {
        tmp = false;
      }
      var inHarm2 = tmp;
      if (inFund || inHarm2) {
        sigPower = sigPower + power[k];
      } else {
        noisePower = noisePower + power[k];
      }
    }
     while (!(k === kMax));
  // Inline function 'kotlin.math.max' call
  var a = sigPower;
  var tmp_0 = Math.max(a, 1.0E-15);
  // Inline function 'kotlin.math.max' call
  var a_0 = noisePower;
  // Inline function 'kotlin.math.log10' call
  var x_1 = tmp_0 / Math.max(a_0, 1.0E-15);
  var snrDb = 10.0 * log10(x_1);
  var sqi = coerceIn((snrDb + 6.0) / 16.0, 0.0, 1.0);
  return new SnrResult(snrDb, sqi);
};
protoOf(SignalFilters).r4 = function (power, df, minHz, maxHz, maxBins) {
  // Inline function 'kotlin.math.max' call
  var b = numberToInt(minHz / df);
  var kStart = Math.max(0, b);
  var tmp0 = power.length - 1 | 0;
  // Inline function 'kotlin.math.min' call
  var b_0 = numberToInt(maxHz / df);
  var kEnd = Math.min(tmp0, b_0);
  // Inline function 'kotlin.math.max' call
  var b_1 = (kEnd - kStart | 0) + 1 | 0;
  var span = Math.max(1, b_1);
  // Inline function 'kotlin.math.min' call
  var outCount = Math.min(span, maxBins);
  var hz = new Float32Array(outCount);
  var pwr = new Float32Array(outCount);
  var maxVal = 1.0E-15;
  var inductionVariable = 0;
  if (inductionVariable < outCount)
    do {
      var i = inductionVariable;
      inductionVariable = inductionVariable + 1 | 0;
      var tmp = i;
      // Inline function 'kotlin.math.max' call
      var b_2 = outCount - 1 | 0;
      var tmp$ret$4 = Math.max(1, b_2);
      var bin = kStart + numberToInt(tmp / tmp$ret$4 * (span - 1 | 0)) | 0;
      hz[i] = bin * df;
      var v = power[bin];
      pwr[i] = v;
      if (v > maxVal)
        maxVal = v;
    }
     while (inductionVariable < outCount);
  var invMax = 1.0 / maxVal;
  var inductionVariable_0 = 0;
  if (inductionVariable_0 < outCount)
    do {
      var i_0 = inductionVariable_0;
      inductionVariable_0 = inductionVariable_0 + 1 | 0;
      pwr[i_0] = pwr[i_0] * invMax;
    }
     while (inductionVariable_0 < outCount);
  return to(hz, pwr);
};
protoOf(SignalFilters).w3 = function (power, df, minHz, maxHz, maxBins, $super) {
  maxBins = maxBins === VOID ? 96 : maxBins;
  return $super === VOID ? this.r4(power, df, minHz, maxHz, maxBins) : $super.r4.call(this, power, df, minHz, maxHz, maxBins);
};
protoOf(SignalFilters).s4 = function (x, maxSamples) {
  // Inline function 'kotlin.collections.isEmpty' call
  if (x.length === 0)
    return new Float32Array(0);
  // Inline function 'kotlin.math.max' call
  var b = x.length - maxSamples | 0;
  var start = Math.max(0, b);
  var count = x.length - start | 0;
  var mean = {_v: 0.0};
  var inductionVariable = start;
  var last = x.length;
  if (inductionVariable < last)
    do {
      var i = inductionVariable;
      inductionVariable = inductionVariable + 1 | 0;
      mean._v = mean._v + x[i];
    }
     while (inductionVariable < last);
  mean._v = mean._v / count;
  var varSum = 0.0;
  var inductionVariable_0 = start;
  var last_0 = x.length;
  if (inductionVariable_0 < last_0)
    do {
      var i_0 = inductionVariable_0;
      inductionVariable_0 = inductionVariable_0 + 1 | 0;
      var d = x[i_0] - mean._v;
      varSum = varSum + d * d;
    }
     while (inductionVariable_0 < last_0);
  // Inline function 'kotlin.math.sqrt' call
  var x_0 = varSum / count;
  // Inline function 'kotlin.math.max' call
  var a = Math.sqrt(x_0);
  var std = Math.max(a, 1.0E-9);
  var tmp = 0;
  var tmp_0 = new Float32Array(count);
  while (tmp < count) {
    var tmp_1 = tmp;
    tmp_0[tmp_1] = (x[start + tmp_1 | 0] - mean._v) / std;
    tmp = tmp + 1 | 0;
  }
  return tmp_0;
};
protoOf(SignalFilters).o3 = function (x, maxSamples, $super) {
  maxSamples = maxSamples === VOID ? 240 : maxSamples;
  return $super === VOID ? this.s4(x, maxSamples) : $super.s4.call(this, x, maxSamples);
};
protoOf(SignalFilters).c4 = function (x, from, to) {
  // Inline function 'kotlin.math.max' call
  var b = to - from | 0;
  var count = Math.max(1, b);
  var s = 0.0;
  var inductionVariable = from;
  if (inductionVariable < to)
    do {
      var i = inductionVariable;
      inductionVariable = inductionVariable + 1 | 0;
      s = s + x[i];
    }
     while (inductionVariable < to);
  return s / count;
};
protoOf(SignalFilters).d4 = function (x, from, to, $super) {
  from = from === VOID ? 0 : from;
  to = to === VOID ? x.length : to;
  return $super === VOID ? this.c4(x, from, to) : $super.c4.call(this, x, from, to);
};
protoOf(SignalFilters).t4 = function (x, from, to) {
  // Inline function 'kotlin.math.max' call
  var b = to - from | 0;
  var count = Math.max(1, b);
  var m = this.c4(x, from, to);
  var s = 0.0;
  var inductionVariable = from;
  if (inductionVariable < to)
    do {
      var i = inductionVariable;
      inductionVariable = inductionVariable + 1 | 0;
      var d = x[i] - m;
      s = s + d * d;
    }
     while (inductionVariable < to);
  // Inline function 'kotlin.math.sqrt' call
  var x_0 = s / count;
  return Math.sqrt(x_0);
};
protoOf(SignalFilters).w2 = function (x, from, to, $super) {
  from = from === VOID ? 0 : from;
  to = to === VOID ? x.length : to;
  return $super === VOID ? this.t4(x, from, to) : $super.t4.call(this, x, from, to);
};
var SignalFilters_instance;
function SignalFilters_getInstance() {
  return SignalFilters_instance;
}
function computePeakToPeakSwing($this, x) {
  if (x.length < 4)
    return 0.0;
  // Inline function 'kotlin.collections.copyOf' call
  // Inline function 'kotlin.js.asDynamic' call
  var sorted = x.slice();
  sort(sorted);
  var lo = sorted[coerceIn_0(numberToInt(sorted.length * 0.05), 0, sorted.length - 1 | 0)];
  var hi = sorted[coerceIn_0(numberToInt(sorted.length * 0.95), 0, sorted.length - 1 | 0)];
  // Inline function 'kotlin.math.max' call
  var b = hi - lo;
  return Math.max(0.0, b);
}
function estimateZeroCrossingRr_0($this, x, fs) {
  if (x.length < 30)
    return null;
  var threshold = 0.12 * SignalFilters_instance.w2(x);
  var lastUpIdx = -1;
  var firstUpIdx = -1;
  var crossings = 0;
  var armed = x[0] < -threshold;
  var inductionVariable = 1;
  var last = x.length;
  if (inductionVariable < last)
    do {
      var i = inductionVariable;
      inductionVariable = inductionVariable + 1 | 0;
      if (!armed && x[i] < -threshold) {
        armed = true;
      } else if (armed && x[i] > threshold) {
        if (firstUpIdx < 0)
          firstUpIdx = i;
        lastUpIdx = i;
        crossings = crossings + 1 | 0;
        armed = false;
      }
    }
     while (inductionVariable < last);
  if (crossings < 2 || lastUpIdx <= firstUpIdx)
    return null;
  var spanSec = (lastUpIdx - firstUpIdx | 0) / fs;
  return 60.0 * (crossings - 1 | 0) / spanSec;
}
function ThermalRespRateEngine() {
  this.u4_1 = new TimeSeriesResampler(2, 45.0);
  this.v4_1 = 0.0;
  this.w4_1 = 0.0;
  this.x4_1 = 0.0;
  this.y4_1 = NaN;
  this.z4_1 = false;
}
protoOf(ThermalRespRateEngine).x2 = function () {
  this.u4_1.j1();
  this.v4_1 = 0.0;
  this.w4_1 = 0.0;
  this.x4_1 = 0.0;
  this.y4_1 = NaN;
  this.z4_1 = false;
};
protoOf(ThermalRespRateEngine).d3 = function () {
  return this.u4_1.d3();
};
protoOf(ThermalRespRateEngine).a5 = function () {
  return this.u4_1.b5() > 0;
};
protoOf(ThermalRespRateEngine).c5 = function (timestampMs, roiMeanTempC, refMeanTempC, minTempC, maxTempC) {
  if (!isFinite(roiMeanTempC))
    return false;
  var diffTemp = isFinite(refMeanTempC) ? roiMeanTempC - refMeanTempC : roiMeanTempC;
  var tmp;
  if (isFinite(this.y4_1)) {
    // Inline function 'kotlin.math.abs' call
    var x = roiMeanTempC - this.y4_1;
    tmp = Math.abs(x) > 1.5;
  } else {
    tmp = false;
  }
  if (tmp) {
    this.z4_1 = true;
  }
  this.y4_1 = roiMeanTempC;
  this.v4_1 = roiMeanTempC;
  if (isFinite(minTempC))
    this.w4_1 = minTempC;
  if (isFinite(maxTempC))
    this.x4_1 = maxTempC;
  // Inline function 'kotlin.doubleArrayOf' call
  var tmp$ret$1 = new Float64Array([diffTemp, roiMeanTempC]);
  return this.u4_1.f3(timestampMs, tmp$ret$1);
};
protoOf(ThermalRespRateEngine).g3 = function (targetDurationSec) {
  var elapsed = this.u4_1.d3();
  var fps = this.u4_1.h3();
  var tmp0_elvis_lhs = this.u4_1.i3(30.0, targetDurationSec);
  var tmp;
  if (tmp0_elvis_lhs == null) {
    return new ThermalRespRateEstimate(0.0, -20.0, 0.0, SignalQualityLevel_POOR_getInstance(), fps, this.v4_1, 0.0, this.w4_1, this.x4_1, this.z4_1, false, this.u4_1.b5() === 0 ? VitalStatus_WAITING_CONTACT_getInstance() : VitalStatus_STABILIZING_getInstance(), new Float32Array(0), new Float32Array(0), new Float32Array(0));
  } else {
    tmp = tmp0_elvis_lhs;
  }
  var resampled = tmp;
  var fs = 30.0;
  var n = resampled.k3_1;
  var minSamples = numberToInt(8.0 * fs);
  if (n < minSamples) {
    return new ThermalRespRateEstimate(0.0, -20.0, 0.0, SignalQualityLevel_POOR_getInstance(), resampled.m3_1, this.v4_1, 0.0, this.w4_1, this.x4_1, this.z4_1, false, VitalStatus_STABILIZING_getInstance(), new Float32Array(0), new Float32Array(0), SignalFilters_instance.o3(SignalFilters_instance.n3(resampled.j3_1[0])));
  }
  var detrended = SignalFilters_instance.n3(resampled.j3_1[0]);
  var clamped = SignalFilters_instance.p3(detrended, 3.0, 15);
  var filtered = SignalFilters_instance.q3(clamped, fs, 0.1, 1.0);
  var stdC = SignalFilters_instance.w2(filtered);
  var swingC = computePeakToPeakSwing(this, filtered);
  var previewWave = SignalFilters_instance.o3(filtered);
  if (stdC < 0.015) {
    return new ThermalRespRateEstimate(0.0, -20.0, 0.0, SignalQualityLevel_POOR_getInstance(), resampled.m3_1, this.v4_1, swingC, this.w4_1, this.x4_1, this.z4_1, false, VitalStatus_LOW_QUALITY_getInstance(), new Float32Array(0), new Float32Array(0), previewWave);
  }
  var power = SignalFilters_instance.r3(filtered, 4096);
  var fftSize = imul(power.length - 1 | 0, 2);
  var df = fs / fftSize;
  // Inline function 'kotlin.math.max' call
  var b = numberToInt(0.1 / df);
  var kMin = Math.max(1, b);
  var tmp0 = power.length - 1 | 0;
  // Inline function 'kotlin.math.min' call
  var b_0 = numberToInt(1.0 / df);
  var kMax = Math.min(tmp0, b_0);
  var bestBin = kMin;
  var bestVal = -1.0;
  var inductionVariable = kMin;
  if (inductionVariable <= kMax)
    do {
      var k = inductionVariable;
      inductionVariable = inductionVariable + 1 | 0;
      if (power[k] > bestVal) {
        bestVal = power[k];
        bestBin = k;
      }
    }
     while (!(k === kMax));
  var peakHz = coerceIn(SignalFilters_instance.s3(power, bestBin, df), 0.1, 1.0);
  var fftRr = peakHz * 60.0;
  var snrRes = SignalFilters_instance.t3(power, df, peakHz, 0.1, 1.0, 0.06, false);
  var finalRr = fftRr;
  var usedZc = false;
  if (snrRes.u3_1 < -4.0) {
    var zcRr = estimateZeroCrossingRr_0(this, filtered, fs);
    var tmp_0;
    if (!(zcRr == null)) {
      tmp_0 = 6.0 <= zcRr ? zcRr <= 60.0 : false;
    } else {
      tmp_0 = false;
    }
    if (tmp_0) {
      finalRr = zcRr;
      usedZc = true;
    }
  }
  var _destruct__k2r9zo = SignalFilters_instance.w3(power, df, 0.1, 1.0);
  var specHz = _destruct__k2r9zo.e2();
  var specPwr = _destruct__k2r9zo.f2();
  var status = snrRes.v3_1 < 0.25 && elapsed >= 12.0 ? VitalStatus_LOW_QUALITY_getInstance() : elapsed >= targetDurationSec ? VitalStatus_COMPLETE_getInstance() : VitalStatus_MEASURING_getInstance();
  return new ThermalRespRateEstimate(finalRr, snrRes.u3_1, snrRes.v3_1, qualityFromSqi(snrRes.v3_1), resampled.m3_1, this.v4_1, swingC, this.w4_1, this.x4_1, this.z4_1, usedZc, status, specHz, specPwr, previewWave);
};
function Sample(timestampMs, values) {
  this.d5_1 = timestampMs;
  this.e5_1 = values;
}
function ResampledResult(channels, uniformCount, durationSec, effectiveFps) {
  this.j3_1 = channels;
  this.k3_1 = uniformCount;
  this.l3_1 = durationSec;
  this.m3_1 = effectiveFps;
}
protoOf(ResampledResult).toString = function () {
  return 'ResampledResult(channels=' + toString(this.j3_1) + ', uniformCount=' + this.k3_1 + ', durationSec=' + this.l3_1 + ', effectiveFps=' + this.m3_1 + ')';
};
function TimeSeriesResampler(channelCount, maxBufferSec) {
  maxBufferSec = maxBufferSec === VOID ? 45.0 : maxBufferSec;
  this.y2_1 = channelCount;
  this.z2_1 = maxBufferSec;
  this.a3_1 = ArrayList_init_$Create$(1400);
  this.b3_1 = -Infinity;
  this.c3_1 = 0.0;
}
protoOf(TimeSeriesResampler).j1 = function () {
  this.a3_1.j1();
  this.b3_1 = -Infinity;
  this.c3_1 = 0.0;
};
protoOf(TimeSeriesResampler).b5 = function () {
  return this.a3_1.w();
};
protoOf(TimeSeriesResampler).d3 = function () {
  if (this.a3_1.w() < 2)
    return 0.0;
  return (last(this.a3_1).d5_1 - first(this.a3_1).d5_1) / 1000.0;
};
protoOf(TimeSeriesResampler).h3 = function () {
  var elapsed = this.d3();
  if (this.a3_1.w() < 2 || elapsed <= 1.0E-6)
    return 0.0;
  return (this.a3_1.w() - 1 | 0) / elapsed;
};
protoOf(TimeSeriesResampler).f3 = function (timestampMs, values) {
  if (!(values.length === this.y2_1) || !isFinite(timestampMs))
    return false;
  var inductionVariable = 0;
  var last = values.length;
  while (inductionVariable < last) {
    var v = values[inductionVariable];
    inductionVariable = inductionVariable + 1 | 0;
    if (!isFinite(v))
      return false;
  }
  // Inline function 'kotlin.collections.isNotEmpty' call
  if (!this.a3_1.h()) {
    var dt = timestampMs - this.b3_1;
    if (dt <= 0.001) {
      return false;
    }
    if (this.a3_1.w() >= 2 && dt > this.c3_1) {
      this.c3_1 = dt;
    }
  }
  this.b3_1 = timestampMs;
  // Inline function 'kotlin.collections.copyOf' call
  // Inline function 'kotlin.js.asDynamic' call
  var tmp$ret$1 = values.slice();
  this.a3_1.g1(new Sample(timestampMs, tmp$ret$1));
  var cutoffMs = timestampMs - this.z2_1 * 1000.0;
  while (this.a3_1.w() > 2 && first(this.a3_1).d5_1 < cutoffMs) {
    this.a3_1.i1(0);
  }
  return true;
};
protoOf(TimeSeriesResampler).i3 = function (targetRateHz, windowSec) {
  if (this.a3_1.w() < 4)
    return null;
  var tEnd = last(this.a3_1).d5_1;
  var tEarliest = first(this.a3_1).d5_1;
  // Inline function 'kotlin.math.max' call
  var b = tEnd - windowSec * 1000.0;
  var tStart = Math.max(tEarliest, b);
  var durationSec = (tEnd - tStart) / 1000.0;
  if (durationSec <= 0.1)
    return null;
  var dtMs = 1000.0 / targetRateHz;
  var count = numberToInt((tEnd - tStart) / dtMs) + 1 | 0;
  if (count < 8)
    return null;
  var rawInWindow = 0;
  var firstRawInWindow = tEnd;
  var srcIdx = 0;
  while (srcIdx < this.a3_1.w() && this.a3_1.i(srcIdx).d5_1 < tStart) {
    srcIdx = srcIdx + 1 | 0;
  }
  if (srcIdx > 0) {
    srcIdx = srcIdx - 1 | 0;
  }
  var inductionVariable = srcIdx;
  var last_0 = this.a3_1.w();
  if (inductionVariable < last_0)
    do {
      var i = inductionVariable;
      inductionVariable = inductionVariable + 1 | 0;
      if (this.a3_1.i(i).d5_1 >= tStart) {
        if (rawInWindow === 0)
          firstRawInWindow = this.a3_1.i(i).d5_1;
        rawInWindow = rawInWindow + 1 | 0;
      }
    }
     while (inductionVariable < last_0);
  var rawSpanSec = (tEnd - firstRawInWindow) / 1000.0;
  var tmp;
  if (rawInWindow >= 2 && rawSpanSec > 1.0E-4) {
    tmp = (rawInWindow - 1 | 0) / rawSpanSec;
  } else {
    tmp = this.h3();
  }
  var fps = tmp;
  var tmp_0 = 0;
  var tmp_1 = this.y2_1;
  // Inline function 'kotlin.arrayOfNulls' call
  var tmp_2 = Array(tmp_1);
  while (tmp_0 < tmp_1) {
    tmp_2[tmp_0] = new Float64Array(count);
    tmp_0 = tmp_0 + 1 | 0;
  }
  var out = tmp_2;
  var idx = srcIdx;
  var inductionVariable_0 = 0;
  if (inductionVariable_0 < count)
    do {
      var k = inductionVariable_0;
      inductionVariable_0 = inductionVariable_0 + 1 | 0;
      var t = tStart + k * dtMs;
      while ((idx + 1 | 0) < this.a3_1.w() && this.a3_1.i(idx + 1 | 0).d5_1 < t) {
        idx = idx + 1 | 0;
      }
      var s0 = this.a3_1.i(idx);
      var s1 = (idx + 1 | 0) < this.a3_1.w() ? this.a3_1.i(idx + 1 | 0) : s0;
      var denom = s1.d5_1 - s0.d5_1;
      var alpha = denom > 1.0E-6 ? coerceIn((t - s0.d5_1) / denom, 0.0, 1.0) : 0.0;
      var inductionVariable_1 = 0;
      var last_1 = this.y2_1;
      if (inductionVariable_1 < last_1)
        do {
          var c = inductionVariable_1;
          inductionVariable_1 = inductionVariable_1 + 1 | 0;
          out[c][k] = s0.e5_1[c] + alpha * (s1.e5_1[c] - s0.e5_1[c]);
        }
         while (inductionVariable_1 < last_1);
    }
     while (inductionVariable_0 < count);
  return new ResampledResult(out, count, durationSec, fps);
};
function appendHrJson($this, sb, hr) {
  if (hr == null) {
    sb.v1('null');
    return Unit_instance;
  }
  sb.s1(_Char___init__impl__6a9atx(123));
  sb.v1('"bpm":').v1(fmt2($this, hr.f5_1)).s1(_Char___init__impl__6a9atx(44));
  sb.v1('"snrDb":').v1(fmt2($this, hr.g5_1)).s1(_Char___init__impl__6a9atx(44));
  sb.v1('"confidenceSqi":').v1(fmt3($this, hr.h5_1)).s1(_Char___init__impl__6a9atx(44));
  sb.v1('"qualityLevel":"').v1(hr.i5_1.j_1).v1('",');
  sb.v1('"effectiveFps":').v1(fmt2($this, hr.j5_1)).s1(_Char___init__impl__6a9atx(44));
  sb.v1('"contactOk":').t1(hr.k5_1).s1(_Char___init__impl__6a9atx(44));
  sb.v1('"selectedRoiIndex":').u1(hr.l5_1).s1(_Char___init__impl__6a9atx(44));
  sb.v1('"status":"').v1(hr.m5_1.j_1).v1('",');
  sb.v1('"spectrumHz":');
  appendFloatArray($this, sb, hr.n5_1);
  sb.s1(_Char___init__impl__6a9atx(44));
  sb.v1('"spectrumPower":');
  appendFloatArray($this, sb, hr.o5_1);
  sb.s1(_Char___init__impl__6a9atx(44));
  sb.v1('"waveform":');
  appendFloatArray($this, sb, hr.p5_1);
  sb.s1(_Char___init__impl__6a9atx(125));
}
function appendRrJson($this, sb, rr) {
  if (rr == null) {
    sb.v1('null');
    return Unit_instance;
  }
  sb.s1(_Char___init__impl__6a9atx(123));
  sb.v1('"breathsPerMin":').v1(fmt2($this, rr.q5_1)).s1(_Char___init__impl__6a9atx(44));
  sb.v1('"snrDb":').v1(fmt2($this, rr.r5_1)).s1(_Char___init__impl__6a9atx(44));
  sb.v1('"confidenceSqi":').v1(fmt3($this, rr.s5_1)).s1(_Char___init__impl__6a9atx(44));
  sb.v1('"qualityLevel":"').v1(rr.t5_1.j_1).v1('",');
  sb.v1('"effectiveFps":').v1(fmt2($this, rr.u5_1)).s1(_Char___init__impl__6a9atx(44));
  sb.v1('"rigidMotionFlag":').t1(rr.v5_1).s1(_Char___init__impl__6a9atx(44));
  sb.v1('"usedZeroCrossingFallback":').t1(rr.w5_1).s1(_Char___init__impl__6a9atx(44));
  sb.v1('"status":"').v1(rr.x5_1.j_1).v1('",');
  sb.v1('"spectrumHz":');
  appendFloatArray($this, sb, rr.y5_1);
  sb.s1(_Char___init__impl__6a9atx(44));
  sb.v1('"spectrumPower":');
  appendFloatArray($this, sb, rr.z5_1);
  sb.s1(_Char___init__impl__6a9atx(44));
  sb.v1('"waveform":');
  var tmp0_elvis_lhs = firstOrNull(rr.a6_1);
  appendFloatArray($this, sb, tmp0_elvis_lhs == null ? new Float32Array(0) : tmp0_elvis_lhs);
  sb.s1(_Char___init__impl__6a9atx(125));
}
function appendThermalRrJson($this, sb, trr) {
  if (trr == null) {
    sb.v1('null');
    return Unit_instance;
  }
  sb.s1(_Char___init__impl__6a9atx(123));
  sb.v1('"breathsPerMin":').v1(fmt2($this, trr.b6_1)).s1(_Char___init__impl__6a9atx(44));
  sb.v1('"snrDb":').v1(fmt2($this, trr.c6_1)).s1(_Char___init__impl__6a9atx(44));
  sb.v1('"confidenceSqi":').v1(fmt3($this, trr.d6_1)).s1(_Char___init__impl__6a9atx(44));
  sb.v1('"qualityLevel":"').v1(trr.e6_1.j_1).v1('",');
  sb.v1('"effectiveFps":').v1(fmt2($this, trr.f6_1)).s1(_Char___init__impl__6a9atx(44));
  sb.v1('"roiMeanTempC":').v1(fmt2($this, trr.g6_1)).s1(_Char___init__impl__6a9atx(44));
  sb.v1('"roiSwingTempC":').v1(fmt3($this, trr.h6_1)).s1(_Char___init__impl__6a9atx(44));
  sb.v1('"minTempC":').v1(fmt2($this, trr.i6_1)).s1(_Char___init__impl__6a9atx(44));
  sb.v1('"maxTempC":').v1(fmt2($this, trr.j6_1)).s1(_Char___init__impl__6a9atx(44));
  sb.v1('"nucStepClamped":').t1(trr.k6_1).s1(_Char___init__impl__6a9atx(44));
  sb.v1('"usedZeroCrossingFallback":').t1(trr.l6_1).s1(_Char___init__impl__6a9atx(44));
  sb.v1('"status":"').v1(trr.m6_1.j_1).v1('",');
  sb.v1('"spectrumHz":');
  appendFloatArray($this, sb, trr.n6_1);
  sb.s1(_Char___init__impl__6a9atx(44));
  sb.v1('"spectrumPower":');
  appendFloatArray($this, sb, trr.o6_1);
  sb.s1(_Char___init__impl__6a9atx(44));
  sb.v1('"waveform":');
  appendFloatArray($this, sb, trr.p6_1);
  sb.s1(_Char___init__impl__6a9atx(125));
}
function appendFloatArray($this, sb, arr) {
  sb.s1(_Char___init__impl__6a9atx(91));
  var inductionVariable = 0;
  var last = arr.length - 1 | 0;
  if (inductionVariable <= last)
    do {
      var i = inductionVariable;
      inductionVariable = inductionVariable + 1 | 0;
      if (i > 0) {
        sb.s1(_Char___init__impl__6a9atx(44));
      }
      var v = arr[i];
      if (isFinite_0(v))
        sb.v1(fmt3($this, v));
      else
        sb.v1('0');
    }
     while (inductionVariable <= last);
  sb.s1(_Char___init__impl__6a9atx(93));
}
function fmt2($this, v) {
  if (!isFinite(v))
    return '0';
  var scaled = roundToLong(v * 100.0);
  var sign = compare(scaled, new Long(0, 0)) < 0 ? '-' : '';
  var absVal = compare(scaled, new Long(0, 0)) < 0 ? negate(scaled) : scaled;
  // Inline function 'kotlin.Long.div' call
  var whole = divide(absVal, fromInt(100));
  // Inline function 'kotlin.Long.rem' call
  var frac = modulo(absVal, fromInt(100));
  var fracStr = compare(frac, new Long(10, 0)) < 0 ? '0' + frac.toString() : frac.toString();
  return sign + whole.toString() + '.' + fracStr;
}
function fmt3($this, v) {
  if (!isFinite(v))
    return '0';
  var scaled = roundToLong(v * 1000.0);
  var sign = compare(scaled, new Long(0, 0)) < 0 ? '-' : '';
  var absVal = compare(scaled, new Long(0, 0)) < 0 ? negate(scaled) : scaled;
  // Inline function 'kotlin.Long.div' call
  var whole = divide(absVal, fromInt(1000));
  // Inline function 'kotlin.Long.rem' call
  var frac = modulo(absVal, fromInt(1000));
  var fracStr = compare(frac, new Long(10, 0)) < 0 ? '00' + frac.toString() : compare(frac, new Long(100, 0)) < 0 ? '0' + frac.toString() : frac.toString();
  return sign + whole.toString() + '.' + fracStr;
}
function VitalsSessionCoordinator(mode, targetDurationSec, torsoWidth, torsoHeight) {
  mode = mode === VOID ? MeasurementMode_DUAL_WEBCAM_RPPG_RR_getInstance() : mode;
  targetDurationSec = targetDurationSec === VOID ? 30.0 : targetDurationSec;
  torsoWidth = torsoWidth === VOID ? 80 : torsoWidth;
  torsoHeight = torsoHeight === VOID ? 96 : torsoHeight;
  this.q6_1 = targetDurationSec;
  this.r6_1 = mode;
  this.s6_1 = new PpgHeartRateEngine();
  this.t6_1 = new RppgHeartRateEngine();
  this.u6_1 = new EulerianRespRateEngine(torsoWidth, torsoHeight);
  this.v6_1 = new ThermalRespRateEngine();
  this.w6_1 = null;
  this.x6_1 = null;
  this.y6_1 = null;
  this.z6_1 = 0;
  this.a7_1 = 0;
}
protoOf(VitalsSessionCoordinator).x2 = function () {
  this.s6_1.x2();
  this.t6_1.x2();
  this.u6_1.x2();
  this.v6_1.x2();
  this.w6_1 = null;
  this.x6_1 = null;
  this.y6_1 = null;
  this.z6_1 = 0;
  this.a7_1 = 0;
};
protoOf(VitalsSessionCoordinator).b7 = function (timestampMs, fullRgb, leftRgb, rightRgb, topRgb, bottomRgb) {
  this.s6_1.b4(timestampMs, fullRgb, leftRgb, rightRgb, topRgb, bottomRgb);
  this.z6_1 = this.z6_1 + 1 | 0;
  if ((this.z6_1 % 5 | 0) === 0 || this.s6_1.d3() < 1.0) {
    this.w6_1 = this.s6_1.g3(this.q6_1);
  }
};
protoOf(VitalsSessionCoordinator).c7 = function (timestampMs, r, g, b) {
  this.t6_1.i4(timestampMs, r, g, b);
  if ((this.z6_1 % 5 | 0) === 0 || this.t6_1.d3() < 1.0) {
    this.w6_1 = this.t6_1.g3(this.q6_1);
  }
};
protoOf(VitalsSessionCoordinator).d7 = function (timestampMs, luma) {
  this.u6_1.e3(timestampMs, luma);
  this.z6_1 = this.z6_1 + 1 | 0;
  if ((this.z6_1 % 5 | 0) === 0 || this.u6_1.d3() < 1.0) {
    this.x6_1 = this.u6_1.g3(this.q6_1);
  }
};
protoOf(VitalsSessionCoordinator).e7 = function (timestampMs, roiMeanTempC, refMeanTempC, minTempC, maxTempC) {
  this.v6_1.c5(timestampMs, roiMeanTempC, refMeanTempC, minTempC, maxTempC);
  this.a7_1 = this.a7_1 + 1 | 0;
  if ((this.a7_1 % 5 | 0) === 0 || this.v6_1.d3() < 1.0) {
    this.y6_1 = this.v6_1.g3(this.q6_1);
  }
};
protoOf(VitalsSessionCoordinator).f7 = function (forceRecompute) {
  var tmp;
  switch (this.r6_1.k_1) {
    case 0:
      var tmp_0;
      if (forceRecompute || this.w6_1 == null) {
        // Inline function 'kotlin.also' call
        var this_0 = this.s6_1.g3(this.q6_1);
        this.w6_1 = this_0;
        tmp_0 = this_0;
      } else {
        tmp_0 = this.w6_1;
      }

      tmp = tmp_0;
      break;
    case 1:
      var tmp_1;
      if (forceRecompute || this.w6_1 == null) {
        // Inline function 'kotlin.also' call
        var this_1 = this.t6_1.g3(this.q6_1);
        this.w6_1 = this_1;
        tmp_1 = this_1;
      } else {
        tmp_1 = this.w6_1;
      }

      tmp = tmp_1;
      break;
    case 2:
    case 3:
      tmp = null;
      break;
    default:
      noWhenBranchMatchedException();
      break;
  }
  var hr = tmp;
  var tmp_2;
  switch (this.r6_1.k_1) {
    case 0:
    case 3:
      tmp_2 = null;
      break;
    case 1:
    case 2:
      var tmp_3;
      if (forceRecompute || this.x6_1 == null) {
        // Inline function 'kotlin.also' call
        var this_2 = this.u6_1.g3(this.q6_1);
        this.x6_1 = this_2;
        tmp_3 = this_2;
      } else {
        tmp_3 = this.x6_1;
      }

      tmp_2 = tmp_3;
      break;
    default:
      noWhenBranchMatchedException();
      break;
  }
  var rr = tmp_2;
  var tmp_4;
  if (this.r6_1.equals(MeasurementMode_THERMAL_ONLY_getInstance()) || this.v6_1.a5()) {
    var tmp_5;
    if (forceRecompute || this.y6_1 == null) {
      // Inline function 'kotlin.also' call
      var this_3 = this.v6_1.g3(this.q6_1);
      this.y6_1 = this_3;
      tmp_5 = this_3;
    } else {
      tmp_5 = this.y6_1;
    }
    tmp_4 = tmp_5;
  } else {
    tmp_4 = null;
  }
  var thermalRr = tmp_4;
  var tmp_6;
  if (!(rr == null) && !(thermalRr == null) && rr.q5_1 > 0.0 && thermalRr.b6_1 > 0.0) {
    // Inline function 'kotlin.math.abs' call
    var x = rr.q5_1 - thermalRr.b6_1;
    tmp_6 = Math.abs(x);
  } else {
    tmp_6 = null;
  }
  var agreementDelta = tmp_6;
  var tmp_7;
  switch (this.r6_1.k_1) {
    case 0:
      tmp_7 = this.s6_1.d3();
      break;
    case 1:
      var tmp0 = this.t6_1.d3();
      // Inline function 'kotlin.math.max' call

      var b = this.u6_1.d3();
      var tmp0_0 = Math.max(tmp0, b);
      // Inline function 'kotlin.math.max' call

      var b_0 = this.v6_1.d3();
      tmp_7 = Math.max(tmp0_0, b_0);
      break;
    case 2:
      var tmp0_1 = this.u6_1.d3();
      // Inline function 'kotlin.math.max' call

      var b_1 = this.v6_1.d3();
      tmp_7 = Math.max(tmp0_1, b_1);
      break;
    case 3:
      tmp_7 = this.v6_1.d3();
      break;
    default:
      noWhenBranchMatchedException();
      break;
  }
  var elapsed = tmp_7;
  // Inline function 'kotlin.math.max' call
  var b_2 = this.q6_1;
  var dur = Math.max(1.0, b_2);
  var progress = coerceIn(elapsed / dur, 0.0, 1.0);
  return new DualVitalsSnapshot(this.r6_1, elapsed, this.q6_1, progress, hr, rr, thermalRr, agreementDelta);
};
protoOf(VitalsSessionCoordinator).g7 = function (forceRecompute) {
  var snap = this.f7(forceRecompute);
  var sb = StringBuilder_init_$Create$(4096);
  sb.s1(_Char___init__impl__6a9atx(123));
  sb.v1('"mode":"').v1(snap.k7_1.j7_1).v1('",');
  sb.v1('"elapsedSec":').v1(fmt2(this, snap.l7_1)).s1(_Char___init__impl__6a9atx(44));
  sb.v1('"targetDurationSec":').v1(fmt2(this, snap.m7_1)).s1(_Char___init__impl__6a9atx(44));
  sb.v1('"progress":').v1(fmt3(this, snap.n7_1)).s1(_Char___init__impl__6a9atx(44));
  sb.v1('"heartRate":');
  appendHrJson(this, sb, snap.o7_1);
  sb.v1(',"respRate":');
  appendRrJson(this, sb, snap.p7_1);
  sb.v1(',"thermalRespRate":');
  appendThermalRrJson(this, sb, snap.q7_1);
  sb.v1(',"rrAgreementDeltaBrMin":');
  var delta = snap.r7_1;
  if (delta == null)
    sb.v1('null');
  else
    sb.v1(fmt2(this, delta));
  sb.s1(_Char___init__impl__6a9atx(125));
  return sb.toString();
};
var MeasurementMode_FINGER_PPG_instance;
var MeasurementMode_DUAL_WEBCAM_RPPG_RR_instance;
var MeasurementMode_RESPIRATORY_ONLY_instance;
var MeasurementMode_THERMAL_ONLY_instance;
function Companion() {
}
protoOf(Companion).s7 = function (id) {
  var tmp0 = get_entries();
  var tmp$ret$0;
  $l$block: {
    // Inline function 'kotlin.collections.firstOrNull' call
    var _iterator__ex2g4s = tmp0.e();
    while (_iterator__ex2g4s.f()) {
      var element = _iterator__ex2g4s.g();
      // Inline function 'kotlin.text.trim' call
      var tmp$ret$2 = toString(trim(isCharSequence(id) ? id : THROW_CCE()));
      if (equals(element.j7_1, tmp$ret$2, true)) {
        tmp$ret$0 = element;
        break $l$block;
      }
    }
    tmp$ret$0 = null;
  }
  var tmp0_elvis_lhs = tmp$ret$0;
  return tmp0_elvis_lhs == null ? MeasurementMode_DUAL_WEBCAM_RPPG_RR_getInstance() : tmp0_elvis_lhs;
};
var Companion_instance;
function Companion_getInstance() {
  return Companion_instance;
}
function values() {
  return [MeasurementMode_FINGER_PPG_getInstance(), MeasurementMode_DUAL_WEBCAM_RPPG_RR_getInstance(), MeasurementMode_RESPIRATORY_ONLY_getInstance(), MeasurementMode_THERMAL_ONLY_getInstance()];
}
function get_entries() {
  if ($ENTRIES == null)
    $ENTRIES = enumEntries(values());
  return $ENTRIES;
}
var MeasurementMode_entriesInitialized;
function MeasurementMode_initEntries() {
  if (MeasurementMode_entriesInitialized)
    return Unit_instance;
  MeasurementMode_entriesInitialized = true;
  MeasurementMode_FINGER_PPG_instance = new MeasurementMode('FINGER_PPG', 0, 'finger_ppg');
  MeasurementMode_DUAL_WEBCAM_RPPG_RR_instance = new MeasurementMode('DUAL_WEBCAM_RPPG_RR', 1, 'dual_rppg');
  MeasurementMode_RESPIRATORY_ONLY_instance = new MeasurementMode('RESPIRATORY_ONLY', 2, 'resp_only');
  MeasurementMode_THERMAL_ONLY_instance = new MeasurementMode('THERMAL_ONLY', 3, 'thermal_only');
}
var $ENTRIES;
function MeasurementMode(name, ordinal, id) {
  Enum.call(this, name, ordinal);
  this.j7_1 = id;
}
var SignalQualityLevel_POOR_instance;
var SignalQualityLevel_FAIR_instance;
var SignalQualityLevel_GOOD_instance;
var SignalQualityLevel_entriesInitialized;
function SignalQualityLevel_initEntries() {
  if (SignalQualityLevel_entriesInitialized)
    return Unit_instance;
  SignalQualityLevel_entriesInitialized = true;
  SignalQualityLevel_POOR_instance = new SignalQualityLevel('POOR', 0);
  SignalQualityLevel_FAIR_instance = new SignalQualityLevel('FAIR', 1);
  SignalQualityLevel_GOOD_instance = new SignalQualityLevel('GOOD', 2);
}
function SignalQualityLevel(name, ordinal) {
  Enum.call(this, name, ordinal);
}
var VitalStatus_WAITING_CONTACT_instance;
var VitalStatus_STABILIZING_instance;
var VitalStatus_MEASURING_instance;
var VitalStatus_COMPLETE_instance;
var VitalStatus_LOW_QUALITY_instance;
var VitalStatus_entriesInitialized;
function VitalStatus_initEntries() {
  if (VitalStatus_entriesInitialized)
    return Unit_instance;
  VitalStatus_entriesInitialized = true;
  VitalStatus_WAITING_CONTACT_instance = new VitalStatus('WAITING_CONTACT', 0);
  VitalStatus_STABILIZING_instance = new VitalStatus('STABILIZING', 1);
  VitalStatus_MEASURING_instance = new VitalStatus('MEASURING', 2);
  VitalStatus_COMPLETE_instance = new VitalStatus('COMPLETE', 3);
  VitalStatus_LOW_QUALITY_instance = new VitalStatus('LOW_QUALITY', 4);
}
function VitalStatus(name, ordinal) {
  Enum.call(this, name, ordinal);
}
function HeartRateEstimate(bpm, snrDb, confidenceSqi, qualityLevel, effectiveFps, contactOk, selectedRoiIndex, status, spectrumHz, spectrumPower, waveform) {
  this.f5_1 = bpm;
  this.g5_1 = snrDb;
  this.h5_1 = confidenceSqi;
  this.i5_1 = qualityLevel;
  this.j5_1 = effectiveFps;
  this.k5_1 = contactOk;
  this.l5_1 = selectedRoiIndex;
  this.m5_1 = status;
  this.n5_1 = spectrumHz;
  this.o5_1 = spectrumPower;
  this.p5_1 = waveform;
}
protoOf(HeartRateEstimate).toString = function () {
  return 'HeartRateEstimate(bpm=' + this.f5_1 + ', snrDb=' + this.g5_1 + ', confidenceSqi=' + this.h5_1 + ', qualityLevel=' + this.i5_1.toString() + ', effectiveFps=' + this.j5_1 + ', contactOk=' + this.k5_1 + ', selectedRoiIndex=' + this.l5_1 + ', status=' + this.m5_1.toString() + ', spectrumHz=' + toString(this.n5_1) + ', spectrumPower=' + toString(this.o5_1) + ', waveform=' + toString(this.p5_1) + ')';
};
function RespRateEstimate(breathsPerMin, snrDb, confidenceSqi, qualityLevel, effectiveFps, rigidMotionFlag, usedZeroCrossingFallback, status, spectrumHz, spectrumPower, regionWaveforms) {
  this.q5_1 = breathsPerMin;
  this.r5_1 = snrDb;
  this.s5_1 = confidenceSqi;
  this.t5_1 = qualityLevel;
  this.u5_1 = effectiveFps;
  this.v5_1 = rigidMotionFlag;
  this.w5_1 = usedZeroCrossingFallback;
  this.x5_1 = status;
  this.y5_1 = spectrumHz;
  this.z5_1 = spectrumPower;
  this.a6_1 = regionWaveforms;
}
protoOf(RespRateEstimate).toString = function () {
  return 'RespRateEstimate(breathsPerMin=' + this.q5_1 + ', snrDb=' + this.r5_1 + ', confidenceSqi=' + this.s5_1 + ', qualityLevel=' + this.t5_1.toString() + ', effectiveFps=' + this.u5_1 + ', rigidMotionFlag=' + this.v5_1 + ', usedZeroCrossingFallback=' + this.w5_1 + ', status=' + this.x5_1.toString() + ', spectrumHz=' + toString(this.y5_1) + ', spectrumPower=' + toString(this.z5_1) + ', regionWaveforms=' + toString(this.a6_1) + ')';
};
function ThermalRespRateEstimate(breathsPerMin, snrDb, confidenceSqi, qualityLevel, effectiveFps, roiMeanTempC, roiSwingTempC, minTempC, maxTempC, nucStepClamped, usedZeroCrossingFallback, status, spectrumHz, spectrumPower, waveform) {
  this.b6_1 = breathsPerMin;
  this.c6_1 = snrDb;
  this.d6_1 = confidenceSqi;
  this.e6_1 = qualityLevel;
  this.f6_1 = effectiveFps;
  this.g6_1 = roiMeanTempC;
  this.h6_1 = roiSwingTempC;
  this.i6_1 = minTempC;
  this.j6_1 = maxTempC;
  this.k6_1 = nucStepClamped;
  this.l6_1 = usedZeroCrossingFallback;
  this.m6_1 = status;
  this.n6_1 = spectrumHz;
  this.o6_1 = spectrumPower;
  this.p6_1 = waveform;
}
protoOf(ThermalRespRateEstimate).toString = function () {
  return 'ThermalRespRateEstimate(breathsPerMin=' + this.b6_1 + ', snrDb=' + this.c6_1 + ', confidenceSqi=' + this.d6_1 + ', qualityLevel=' + this.e6_1.toString() + ', effectiveFps=' + this.f6_1 + ', roiMeanTempC=' + this.g6_1 + ', roiSwingTempC=' + this.h6_1 + ', minTempC=' + this.i6_1 + ', maxTempC=' + this.j6_1 + ', nucStepClamped=' + this.k6_1 + ', usedZeroCrossingFallback=' + this.l6_1 + ', status=' + this.m6_1.toString() + ', spectrumHz=' + toString(this.n6_1) + ', spectrumPower=' + toString(this.o6_1) + ', waveform=' + toString(this.p6_1) + ')';
};
function DualVitalsSnapshot(mode, elapsedSec, targetDurationSec, progress, heartRate, respRate, thermalRespRate, rrAgreementDeltaBrMin) {
  thermalRespRate = thermalRespRate === VOID ? null : thermalRespRate;
  rrAgreementDeltaBrMin = rrAgreementDeltaBrMin === VOID ? null : rrAgreementDeltaBrMin;
  this.k7_1 = mode;
  this.l7_1 = elapsedSec;
  this.m7_1 = targetDurationSec;
  this.n7_1 = progress;
  this.o7_1 = heartRate;
  this.p7_1 = respRate;
  this.q7_1 = thermalRespRate;
  this.r7_1 = rrAgreementDeltaBrMin;
}
protoOf(DualVitalsSnapshot).toString = function () {
  return 'DualVitalsSnapshot(mode=' + this.k7_1.toString() + ', elapsedSec=' + this.l7_1 + ', targetDurationSec=' + this.m7_1 + ', progress=' + this.n7_1 + ', heartRate=' + toString_0(this.o7_1) + ', respRate=' + toString_0(this.p7_1) + ', thermalRespRate=' + toString_0(this.q7_1) + ', rrAgreementDeltaBrMin=' + this.r7_1 + ')';
};
function qualityFromSqi(sqi) {
  return sqi >= 0.65 ? SignalQualityLevel_GOOD_getInstance() : sqi >= 0.35 ? SignalQualityLevel_FAIR_getInstance() : SignalQualityLevel_POOR_getInstance();
}
function MeasurementMode_FINGER_PPG_getInstance() {
  MeasurementMode_initEntries();
  return MeasurementMode_FINGER_PPG_instance;
}
function MeasurementMode_DUAL_WEBCAM_RPPG_RR_getInstance() {
  MeasurementMode_initEntries();
  return MeasurementMode_DUAL_WEBCAM_RPPG_RR_instance;
}
function MeasurementMode_RESPIRATORY_ONLY_getInstance() {
  MeasurementMode_initEntries();
  return MeasurementMode_RESPIRATORY_ONLY_instance;
}
function MeasurementMode_THERMAL_ONLY_getInstance() {
  MeasurementMode_initEntries();
  return MeasurementMode_THERMAL_ONLY_instance;
}
function SignalQualityLevel_POOR_getInstance() {
  SignalQualityLevel_initEntries();
  return SignalQualityLevel_POOR_instance;
}
function SignalQualityLevel_FAIR_getInstance() {
  SignalQualityLevel_initEntries();
  return SignalQualityLevel_FAIR_instance;
}
function SignalQualityLevel_GOOD_getInstance() {
  SignalQualityLevel_initEntries();
  return SignalQualityLevel_GOOD_instance;
}
function VitalStatus_WAITING_CONTACT_getInstance() {
  VitalStatus_initEntries();
  return VitalStatus_WAITING_CONTACT_instance;
}
function VitalStatus_STABILIZING_getInstance() {
  VitalStatus_initEntries();
  return VitalStatus_STABILIZING_instance;
}
function VitalStatus_MEASURING_getInstance() {
  VitalStatus_initEntries();
  return VitalStatus_MEASURING_instance;
}
function VitalStatus_COMPLETE_getInstance() {
  VitalStatus_initEntries();
  return VitalStatus_COMPLETE_instance;
}
function VitalStatus_LOW_QUALITY_getInstance() {
  VitalStatus_initEntries();
  return VitalStatus_LOW_QUALITY_instance;
}
function set_activeWebSession(_set____db54di) {
  _init_properties_JsVitalsBridge_kt__4kjhg9();
  activeWebSession = _set____db54di;
}
function get_activeWebSession() {
  _init_properties_JsVitalsBridge_kt__4kjhg9();
  return activeWebSession;
}
var activeWebSession;
function initVitalsSession(modeId, targetDurationSec, torsoWidth, torsoHeight) {
  _init_properties_JsVitalsBridge_kt__4kjhg9();
  set_activeWebSession(new VitalsSessionCoordinator(Companion_instance.s7(modeId), targetDurationSec, torsoWidth, torsoHeight));
}
function resetVitalsSession() {
  _init_properties_JsVitalsBridge_kt__4kjhg9();
  get_activeWebSession().x2();
}
function pushFingerPpgRois(timestampMs, rFull, gFull, bFull, rLeft, gLeft, bLeft, rRight, gRight, bRight, rTop, gTop, bTop, rBot, gBot, bBot) {
  _init_properties_JsVitalsBridge_kt__4kjhg9();
  var tmp = get_activeWebSession();
  // Inline function 'kotlin.doubleArrayOf' call
  var tmp_0 = new Float64Array([rFull, gFull, bFull]);
  // Inline function 'kotlin.doubleArrayOf' call
  var tmp_1 = new Float64Array([rLeft, gLeft, bLeft]);
  // Inline function 'kotlin.doubleArrayOf' call
  var tmp_2 = new Float64Array([rRight, gRight, bRight]);
  // Inline function 'kotlin.doubleArrayOf' call
  var tmp_3 = new Float64Array([rTop, gTop, bTop]);
  // Inline function 'kotlin.doubleArrayOf' call
  var tmp$ret$4 = new Float64Array([rBot, gBot, bBot]);
  tmp.b7(timestampMs, tmp_0, tmp_1, tmp_2, tmp_3, tmp$ret$4);
}
function pushFaceRgb(timestampMs, r, g, b) {
  _init_properties_JsVitalsBridge_kt__4kjhg9();
  get_activeWebSession().c7(timestampMs, r, g, b);
}
function pushTorsoLumaLatin1(timestampMs, lumaCodeUnits) {
  _init_properties_JsVitalsBridge_kt__4kjhg9();
  var len = lumaCodeUnits.length;
  var floats = new Float32Array(len);
  var inv255 = 1.0 / 255.0;
  var inductionVariable = 0;
  if (inductionVariable < len)
    do {
      var i = inductionVariable;
      inductionVariable = inductionVariable + 1 | 0;
      // Inline function 'kotlin.code' call
      var this_0 = charCodeAt(lumaCodeUnits, i);
      floats[i] = (Char__toInt_impl_vasixd(this_0) & 255) * inv255;
    }
     while (inductionVariable < len);
  get_activeWebSession().d7(timestampMs, floats);
}
function pushThermalTempSample(timestampMs, roiMeanTempC, refMeanTempC, minTempC, maxTempC) {
  _init_properties_JsVitalsBridge_kt__4kjhg9();
  get_activeWebSession().e7(timestampMs, roiMeanTempC, refMeanTempC, minTempC, maxTempC);
}
function getVitalsSnapshotJson(forceRecompute) {
  _init_properties_JsVitalsBridge_kt__4kjhg9();
  return get_activeWebSession().g7(forceRecompute);
}
var properties_initialized_JsVitalsBridge_kt_ioxyl7;
function _init_properties_JsVitalsBridge_kt__4kjhg9() {
  if (!properties_initialized_JsVitalsBridge_kt_ioxyl7) {
    properties_initialized_JsVitalsBridge_kt_ioxyl7 = true;
    activeWebSession = new VitalsSessionCoordinator();
  }
}
//region block: init
SignalFilters_instance = new SignalFilters();
Companion_instance = new Companion();
//endregion
//region block: exports
export {
  initVitalsSession as initVitalsSession,
  resetVitalsSession as resetVitalsSession,
  pushFingerPpgRois as pushFingerPpgRois,
  pushFaceRgb as pushFaceRgb,
  pushTorsoLumaLatin1 as pushTorsoLumaLatin1,
  pushThermalTempSample as pushThermalTempSample,
  getVitalsSnapshotJson as getVitalsSnapshotJson,
};
//endregion

//# sourceMappingURL=vitals-core-js.mjs.map
