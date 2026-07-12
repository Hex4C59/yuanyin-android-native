/* NUMfft_core.h
** Transform from NUMfft_core.h in Praat 5.0.20
** Fast discrete Fourier and cosine transforms and inverses
**
**
** Author: Chunming Wei
** Data: 2008.05.10, created
** CCNT lab ZJU
*/

#pragma once

#include <stdio.h>
#include <math.h>
#include "Common.h"

//#define FFT_DATA_TYPE double
//#define NUMundefined  HUGE_VAL

class NUMfft_core
{
public:
	/// default construction
	NUMfft_core(void);
	/// default destruction
	~NUMfft_core(void);

	static void drfti1 (long n, double * wa, long *ifac);

	static void NUMrffti (long n, double * wsave, long *ifac);


	static void dradf2 (long ido, long l1, double * cc, double * ch, double * wa1);

	static void dradf4 (long ido, long l1, double * cc, double * ch, double * wa1, double * wa2, double * wa3);

	static void dradfg (long ido, long ip, long l1, long idl1, double * cc,
						double * c1, double * c2, double * ch, double * ch2, double * wa);

	static void drftf1 (long n, double * c, double * ch, double * wa, long *ifac);


	static void dradb2 (long ido, long l1, double * cc, double * ch, double * wa1);

	static void dradb3 (long ido, long l1, double * cc, double * ch, double * wa1, double * wa2);

	static void dradb4 (long ido, long l1, double * cc, double * ch, double * wa1, double * wa2, double * wa3);

	static void dradbg (long ido, long ip, long l1, long idl1, double * cc,
						double * c1, double * c2, double * ch, double * ch2, double * wa);

	static void drftb1 (long n, double * c, double * ch, double * wa, long *ifac);

	//static double NUM_interpolate_sinc (double y [], long nx, double x, long maxDepth);
};
