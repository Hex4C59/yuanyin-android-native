/* NUMfft.h
** Transform from NUM2.h, NUMfft_d.c & NUMfft_core.h in Praat 5.0.20
** Do fft for double data
**
**
** Author: Chunming Wei
** Data: 2008.05.08, created
** CCNT lab ZJU
*/

#pragma once

#include "NUMMatrix.h"
#include "NUMfft_core.h"

class NUMfft
{
private:
	long   m_lN;	//data length
	double *m_pTrigcache;
	long   *m_pSplitcache;
public:
	/// default construction
	NUMfft(void);
	/// default destruction
	~NUMfft(void);

	/// Initialize the fft table
	/// @param n - [in] data size
	/// @return error code, 0 for succ, otherwise error
	int NUMfft_Table_init (long n);

	/// Free fft table
	void NUMfft_Table_free (void);

	void NUMfft_forward (double *data);

	void NUMfft_backward (double *data);
};
