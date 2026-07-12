#include "Sound_to_Pitch.h"

#define AC_HANNING  0
#define AC_GAUSS  1
#define FCC_NORMAL  2
#define FCC_ACCURATE  3
#define SCC_NORMAL  4
#define SCC_ACCURATE  5
#define MAXIMUM_NUMBER_OF_CHANNELS  2

//#define NUM_PEAK_INTERPOLATE_SINC70  3
//#define NUM_PEAK_INTERPOLATE_SINC700  4

extern double NUM_interpolate_sinc (double y [], long nx, double x, long maxDepth);
extern double NUMimproveExtremum (double *y, long nx, long ixmid, int interpolation, double *ixmid_real, int isMaximum);

Sound_to_Pitch::Sound_to_Pitch()
{
}

Sound_to_Pitch::~Sound_to_Pitch()
{
}

int Sound_to_Pitch::Sound_to_Pitch_any(Sound *pSound, Pitch *pPitch, double dt, double minimumPitch,
									   double periodsPerWindow, int maxnCandidates, int method,
									   double silenceThreshold, double voicingThreshold, double octaveCost,
									   double octaveJumpCost, double voicedUnvoicedCost, double ceiling)
{
	long channel;
	int ret = 0;
	if(pSound->GetNy() > MAXIMUM_NUMBER_OF_CHANNELS)
		return E_MORE_THAN_TWO_CHANNEL;
	double duration, t1;
	long i, j;
	double dt_window;   /* Window length in seconds. */
	long nsamp_window = 0, halfnsamp_window;   /* Number of samples per window. */
	long nFrames, minimumLag, maximumLag;
	long iframe, nsampFFT, *imax = NULL;
	double **frame = NULL, *ac = NULL, *r = NULL, *window = NULL, *windowR = NULL, globalPeak;
	double interpolation_depth;
	long nsamp_period, halfnsamp_period;   /* Number of samples in longest period. */
	long brent_ixmax, brent_depth;
	NUMfft * pFftTable = new NUMfft();	//maybe need to be modified

	assert (maxnCandidates >= 2);
	assert (method >= AC_HANNING && method <= FCC_ACCURATE);

	if (maxnCandidates < ceiling / minimumPitch) maxnCandidates = (int)(ceiling / minimumPitch);

	if (dt <= 0.0) dt = periodsPerWindow / minimumPitch / 4.0;	/* e.g. 3 periods, 75 Hz: 10 milliseconds. */
	//printf("dt:%f",dt);
	switch (method)
	{
	case AC_HANNING:
		brent_depth = NUM_PEAK_INTERPOLATE_SINC70;
		interpolation_depth = 0.5;
		break;
	case AC_GAUSS:
		periodsPerWindow *= 2;   /* Because Gaussian window is twice as long. */
		brent_depth = NUM_PEAK_INTERPOLATE_SINC700;
		interpolation_depth = 0.25;   /* Because Gaussian window is twice as long. */
		break;
	case FCC_NORMAL:
		brent_depth = NUM_PEAK_INTERPOLATE_SINC70;
		interpolation_depth = 1.0;
		break;
	case FCC_ACCURATE:
		brent_depth = NUM_PEAK_INTERPOLATE_SINC700;
		interpolation_depth = 1.0;
		break;
	}
	duration = pSound->GetDx() * pSound->GetNx();
	if (minimumPitch < periodsPerWindow / duration)
	{
		ret = E_MIN_PITCH_LARGE;
		goto end;
	}

	/*
	 * Determine the number of samples in the longest period.
	 * We need this to compute the local mean of the sound (looking one period in both directions),
	 * and to compute the local peak of the sound (looking half a period in both directions).
	 */
	nsamp_period = (long)floor (1 / pSound->GetDx() / minimumPitch);
	halfnsamp_period = nsamp_period / 2 + 1;

	if (ceiling > 0.5 / pSound->GetDx()) ceiling = 0.5 / pSound->GetDx();

	/*
	 * Determine window length in seconds and in samples.
	 */
	dt_window = periodsPerWindow / minimumPitch;
	nsamp_window = (long)floor (dt_window / pSound->GetDx());
	halfnsamp_window = nsamp_window / 2 - 1;
	if (halfnsamp_window < 2)
	{
		ret = E_ANALYSIS_WINDOW_SHORT;
		goto end;
	}
	nsamp_window = halfnsamp_window * 2;

	/*
	 * Determine the minimum and maximum lags.
	 */
	minimumLag = (long)floor (1 / pSound->GetDx() / ceiling);
	if (minimumLag < 2) minimumLag = 2;
	maximumLag = (long)floor (nsamp_window / periodsPerWindow) + 2;
	if (maximumLag > nsamp_window) maximumLag = nsamp_window;

	/*
	 * Determine the number of frames.
	 * Fit as many frames as possible symmetrically in the total duration.
	 * We do this even for the forward cross-correlation method,
	 * because that allows us to compare the two methods.
	 */
	if( (ret = pSound->Sampled_shortTermAnalysis(method >= FCC_NORMAL ? 1 / minimumPitch + dt_window : dt_window, dt, & nFrames, & t1)) != S_SUCC )
		goto end;

	/*
	 * Create the resulting pitch contour.
	 */
	if( (ret = pPitch->Pitch_create(pSound->GetXmin(), pSound->GetXmax(), nFrames, dt, t1, ceiling, maxnCandidates)) != S_SUCC )
		goto end;

	/*
	 * Compute the global absolute peak for determination of silence threshold.
	 */
	globalPeak = 0.0;
	for (/*long */channel = 1; channel <= pSound->GetNy(); channel ++)
	{
		double mean = 0.0;
		for (i = 1; i <= pSound->GetNx(); i ++)
		{
			mean += pSound->GetZatXY(channel, i);
		}
		mean /= pSound->GetNx();
		for (i = 1; i <= pSound->GetNx(); i ++)
		{
			double value = fabs (pSound->GetZatXY(channel, i) - mean);
			if (value > globalPeak) globalPeak = value;
		}
	}
	if (globalPeak == 0.0)	//for voiceless sound, just return
		return S_SUCC;

	if (method >= FCC_NORMAL)	/* For cross-correlation analysis. */
	{
		/*
		* Create buffer for cross-correlation analysis.
		*/
		if( !(frame = (double **)NUMMatrix::Alloc_matrix(sizeof(double), 1, pSound->GetNy(), 1, nsamp_window)) )
		{
			ret = E_MEM_ALLOC_MATRIX;
			goto end;
		}
		brent_ixmax = (long)(nsamp_window * interpolation_depth);
	}
	else	/* For autocorrelation analysis. */
	{
		/*
		* Compute the number of samples needed for doing FFT.
		* To avoid edge effects, we have to append zeroes to the window.
		* The maximum lag considered for maxima is maximumLag.
		* The maximum lag used in interpolation is nsamp_window * interpolation_depth.
		*/
		nsampFFT = 1; while (nsampFFT < nsamp_window * (1 + interpolation_depth)) nsampFFT *= 2;

		/*
		* Create buffers for autocorrelation analysis.
		*/
		if( !(frame = (double **)NUMMatrix::Alloc_matrix(sizeof(double), 1, pSound->GetNy(), 1, nsampFFT)) )
		{
			ret = E_MEM_ALLOC_MATRIX;
			goto end;
		}

		if( !(windowR = (double *)NUMMatrix::Alloc_vector(sizeof(double), 1, nsampFFT)) )
		{
			ret = E_MEM_ALLOC_VECTOR;
			goto end;
		}

		if( !(window = (double *)NUMMatrix::Alloc_vector(sizeof(double), 1, nsamp_window)) )
		{
			ret = E_MEM_ALLOC_VECTOR;
			goto end;
		}

		if( pFftTable->NUMfft_Table_init(nsampFFT) != S_SUCC )
		{
			ret = E_FFT_TABLE_INIT;
			goto end;
		}

		if( !(ac = (double *)NUMMatrix::Alloc_vector(sizeof(double), 1, nsampFFT)) )
		{
			ret = E_MEM_ALLOC_VECTOR;
			goto end;
		}

		/*
		* A Gaussian or Hanning window is applied against phase effects.
		* The Hanning window is 2 to 5 dB better for 3 periods/window.
		* The Gaussian window is 25 to 29 dB better for 6 periods/window.
		*/
		if (method == AC_GAUSS)
		{	/* Gaussian window. */
			double imid = 0.5 * (nsamp_window + 1), edge = exp (-12.0);
			for (i = 1; i <= nsamp_window; i ++)
				window [i] = (exp (-48.0 * (i - imid) * (i - imid) /
					(nsamp_window + 1) / (nsamp_window + 1)) - edge) / (1 - edge);
		}
		else
		{	/* Hanning window. */
			for (i = 1; i <= nsamp_window; i ++)
				window [i] = 0.5 - 0.5 * cos (i * 2 * NUMpi / (nsamp_window + 1));
		}

		/*
		* Compute the normalized autocorrelation of the window.
		*/
		for (i = 1; i <= nsamp_window; i ++) windowR [i] = window [i];
		pFftTable->NUMfft_forward(windowR);
		windowR [1] *= windowR [1];   /* DC component. */
		for (i = 2; i < nsampFFT; i += 2)
		{
			windowR [i] = windowR [i] * windowR [i] + windowR [i+1] * windowR [i+1];
			windowR [i + 1] = 0.0;   /* Power spectrum: square and zero. */
		}
		windowR [nsampFFT] *= windowR [nsampFFT];   /* Nyquist frequency. */
		pFftTable->NUMfft_backward(windowR);	/* Autocorrelation. */
		for (i = 2; i <= nsamp_window; i ++) windowR [i] /= windowR [1];   /* Normalize. */
		windowR [1] = 1.0;   /* Normalize. */

		brent_ixmax = (long)(nsamp_window * interpolation_depth);
	}

	if( !(r = (double *)NUMMatrix::Alloc_vector(sizeof(double), - nsamp_window, nsamp_window)) ||
		!(imax = (long *)NUMMatrix::Alloc_vector(sizeof(long), 1, maxnCandidates)) )
	{
		ret = E_MEM_ALLOC_VECTOR;
		goto end;
	}

	for (iframe = 1; iframe <= nFrames; iframe ++)
	{
		Pitch_Frame * pitchFrame = pPitch->GetFrameAtI(iframe);
		double t = pPitch->Sampled_indexToX(iframe);
		double localPeak;
		long leftSample = pSound->Sampled_xToLowIndex(t);
		long rightSample = leftSample + 1;
		long startSample, endSample;
		long channel;

		double localMean [1+MAXIMUM_NUMBER_OF_CHANNELS];
		for (/*long */channel = 1; channel <= pSound->GetNy(); channel ++)
		{
			/*
			 * Compute the local mean; look one longest period to both sides.
			 */
			startSample = rightSample - nsamp_period;
			endSample = leftSample + nsamp_period;
			assert (startSample >= 1);
			assert (endSample <= pSound->GetNx());
			localMean [channel] = 0.0;
			for (i = startSample; i <= endSample; i ++)
			{
				localMean [channel] += pSound->GetZatXY(channel, i);
			}
			localMean [channel] /= 2 * nsamp_period;

			/*
			 * Copy a window to a frame and subtract the local mean.
			 * We are going to kill the DC component before windowing.
			 */
			startSample = rightSample - halfnsamp_window;
			endSample = leftSample + halfnsamp_window;
			assert (startSample >= 1);
			assert (endSample <= pSound->GetNx());
			if (method < FCC_NORMAL)
			{
				for (j = 1, i = startSample; j <= nsamp_window; j ++)
					frame [channel] [j] = (pSound->GetZatXY(channel, i++) - localMean [channel]) * window [j];
				for (j = nsamp_window + 1; j <= nsampFFT; j ++)
					frame [channel] [j] = 0.0;
			}
			else
			{
				for (j = 1, i = startSample; j <= nsamp_window; j ++)
					frame [channel] [j] = pSound->GetZatXY(channel, i++) - localMean [channel];
			}
		}

		/*
		 * Compute the local peak; look half a longest period to both sides.
		 */
		localPeak = 0.0;
		if ((startSample = halfnsamp_window + 1 - halfnsamp_period) < 1) startSample = 1;
		if ((endSample = halfnsamp_window + halfnsamp_period) > nsamp_window) endSample = nsamp_window;
		for (/*long */channel = 1; channel <= pSound->GetNy(); channel ++)
		{
			for (j = startSample; j <= endSample; j ++)
			{
				double value = fabs (frame [channel] [j]);
				if (value > localPeak) localPeak = value;
			}
		}
		pitchFrame->intensity = localPeak > globalPeak ? 1.0 : localPeak / globalPeak;

		//add by weihli

		/*if(iframe == 1 || iframe == 2)
		{
			tmp += localPeak;
			if(iframe == 2)
			{
				tmp /= 2.0;
				if(tmp > 0.009 && globalPeak < 0.45)
				{
					voicingThreshold = 0.6;
				}
				else
				{
					voicingThreshold = 0.5;
				}
			}
		}*/
		/*
		 * Compute the correlation into the array 'r'.
		 */
		if (method >= FCC_NORMAL)
		{
			double startTime = t - 0.5 * (1.0 / minimumPitch + dt_window);
			long localSpan = maximumLag + nsamp_window, localMaximumLag, offset;
			if( (startSample = pSound->Sampled_xToLowIndex(startTime)) < 1 ) startSample = 1;
			if (localSpan > pSound->GetNx() + 1 - startSample) localSpan = pSound->GetNx() + 1 - startSample;
			localMaximumLag = localSpan - nsamp_window;
			offset = startSample - 1;
			double sumx2 = 0;   /* Sum of squares. */
			for (long channel = 1; channel <= pSound->GetNy(); channel ++)
			{
				double *amp = pSound->GetChannelPtr(channel) + offset;
				for (i = 1; i <= nsamp_window; i ++)
				{
					double x = amp [i] - localMean [channel];
					sumx2 += x * x;
				}
			}
			double sumy2 = sumx2;   /* At zero lag, these are still equal. */
			r [0] = 1.0;
			for (i = 1; i <= localMaximumLag; i ++)
			{
				double product = 0.0;
				for (long channel = 1; channel <= pSound->GetNy(); channel ++)
				{
					double *amp = pSound->GetChannelPtr(channel) + offset;
					double y0 = amp [i] - localMean [channel];
					double yZ = amp [i + nsamp_window] - localMean [channel];
					sumy2 += yZ * yZ - y0 * y0;
					for (j = 1; j <= nsamp_window; j ++)
					{
						double x = amp [j] - localMean [channel];
						double y = amp [i + j] - localMean [channel];
						product += x * y;
					}
				}
				r [- i] = r [i] = product / sqrt (sumx2 * sumy2);
			}
		}
		else
		{
			/*
			 * The FFT of the autocorrelation is the power spectrum.
			 */
			for (i = 1; i <= nsampFFT; i ++)
			{
				ac [i] = 0.0;
			}
			for (long channel = 1; channel <= pSound->GetNy(); channel ++)
			{
				pFftTable->NUMfft_forward(frame [channel]);		/* Complex spectrum. */
				ac [1] += frame [channel] [1] * frame [channel] [1];   /* DC component. */
				for (i = 2; i < nsampFFT; i += 2)
				{
					ac [i] += frame [channel] [i] * frame [channel] [i] + frame [channel] [i+1] * frame [channel] [i+1]; /* Power spectrum. */
				}
				ac [nsampFFT] += frame [channel] [nsampFFT] * frame [channel] [nsampFFT];   /* Nyquist frequency. */
			}
			pFftTable->NUMfft_backward(ac);		/* Autocorrelation. */

			/*
			 * Normalize the autocorrelation to the value with zero lag,
			 * and divide it by the normalized autocorrelation of the window.
			 */
			r [0] = 1.0;
			for (i = 1; i <= brent_ixmax; i ++)
				r [- i] = r [i] = ac [i + 1] / (ac [1] * windowR [i + 1]);
		}

		/*
		 * Create (too much) space for candidates.
		 */
		if( (ret = pPitch->Pitch_Frame_init(pitchFrame, maxnCandidates)) != S_SUCC )
			goto end;

		/*
		 * Register the first candidate, which is always present: voicelessness.
		 */
		pitchFrame->nCandidates = 1;
		pitchFrame->candidate[1].frequency = 0.0;   /* Voiceless: always present. */
		pitchFrame->candidate[1].strength = 0.0;

		/*
		 * Shortcut: absolute silence is always voiceless.
		 * Go to next frame.
		 */
		if (localPeak == 0) continue;

		/*
		 * Find the strongest maxima of the correlation of this frame,
		 * and register them as candidates.
		 */
		imax [1] = 0;
		for (i = 2; i < maximumLag && i < brent_ixmax; i ++)
			if (r [i] > 0.5 * voicingThreshold && /* Not too unvoiced? */
				r [i] > r [i-1] && r [i] >= r [i+1])   /* Maximum? */
			{
				int place = 0;

				/*
				 * Use parabolic interpolation for first estimate of frequency,
				 * and sin(x)/x interpolation to compute the strength of this frequency.
				 */
				double dr = 0.5 * (r [i+1] - r [i-1]), d2r = 2 * r [i] - r [i-1] - r [i+1];
				double frequencyOfMaximum = 1 / pSound->GetDx() / (i + dr / d2r);
				long offset = - brent_ixmax - 1;
				double strengthOfMaximum = /* method & 1 ? */
					NUM_interpolate_sinc (r + offset, brent_ixmax - offset, 1 / pSound->GetDx() / frequencyOfMaximum - offset, 30)
				/* : r [i] + 0.5 * dr * dr / d2r */;
				/* High values due to short windows are to be reflected around 1. */
				if (strengthOfMaximum > 1.0) strengthOfMaximum = 1.0 / strengthOfMaximum;

				/*
				 * Find a place for this maximum.
				 */
				if (pitchFrame->nCandidates < pPitch->GetMaxnCand())	/* Is there still a free place? */
				{
					place = ++ pitchFrame->nCandidates;
				}
				else
				{
					/* Try the place of the weakest candidate so far. */
					double weakest = 2;
					int iweak;
					for (iweak = 2; iweak <= pPitch->GetMaxnCand(); iweak ++)
					{
						/* High frequencies are to be favoured */
						/* if we want to analyze a perfectly periodic signal correctly. */
						double localStrength = pitchFrame->candidate[iweak].strength - octaveCost *
							NUMlog2 (minimumPitch / pitchFrame->candidate[iweak].frequency);
						if (localStrength < weakest) { weakest = localStrength; place = iweak; }
					}

					/* If this maximum is weaker than the weakest candidate so far, give it no place. */
					if (strengthOfMaximum - octaveCost * NUMlog2 (minimumPitch / frequencyOfMaximum) <= weakest)
						place = 0;
				}
				if (place)		/* Have we found a place for this candidate? */
				{
					pitchFrame->candidate[place].frequency = frequencyOfMaximum;
					pitchFrame->candidate[place].strength = strengthOfMaximum;
					imax [place] = i;
				}
			}

		/*
		 * Second pass: for extra precision, maximize sin(x)/x interpolation ('sinc').
		 */
		for (i = 2; i <= pitchFrame->nCandidates; i ++)
		{
			if (method != AC_HANNING || pitchFrame->candidate[i].frequency > 0.0 / pSound->GetDx())
			{
				double xmid, ymid;
				long offset = - brent_ixmax - 1;
				ymid = NUMimproveMaximum (r + offset, brent_ixmax - offset, imax [i] - offset,
					pitchFrame->candidate[i].frequency > 0.3 / pSound->GetDx() ? NUM_PEAK_INTERPOLATE_SINC700 : brent_depth, & xmid);
				xmid += offset;
				pitchFrame->candidate[i].frequency = 1.0 / pSound->GetDx() / xmid;
				if (ymid > 1.0) ymid = 1.0 / ymid;
				pitchFrame->candidate[i].strength = ymid;
			}
		}
	}	/* Next frame. */

	/// No formant pull
	pPitch->Pitch_pathFinder(silenceThreshold, voicingThreshold, octaveCost, octaveJumpCost, voicedUnvoicedCost, ceiling, 0);

end:
	NUMMatrix::Free_matrix(sizeof(double), frame, 1, 1);
	NUMMatrix::Free_vector(sizeof(double), ac, 1);
	NUMMatrix::Free_vector(sizeof(double), window, 1);
	NUMMatrix::Free_vector(sizeof(double), windowR, 1);
	NUMMatrix::Free_vector(sizeof(double), r, - nsamp_window);
	NUMMatrix::Free_vector(sizeof(long), imax, 1);
	//pFftTable->NUMfft_Table_free();
	delete pFftTable;
	//iferror forget (thee);
	return ret;
}
