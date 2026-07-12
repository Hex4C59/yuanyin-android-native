#include "NUMfft.h"

NUMfft::NUMfft()
{
	m_lN          = 0;
	m_pTrigcache  = NULL;
	m_pSplitcache = NULL;
}

NUMfft::~NUMfft()
{
	NUMfft_Table_free();
}

int NUMfft::NUMfft_Table_init(long n)
{
	//int status = 0;

	m_lN = n;

	m_pTrigcache = (double *)NUMMatrix::Alloc_vector(sizeof(double), 0, 3 * n - 1);
	if (m_pTrigcache == NULL) return E_MEM_ALLOC_VECTOR;

	m_pSplitcache = (long *)NUMMatrix::Alloc_vector(sizeof(long), 0, 31);
	if(m_pSplitcache == NULL)
	{
		NUMfft_Table_free();
		return E_MEM_ALLOC_VECTOR;
	}

	NUMfft_core::NUMrffti(m_lN, m_pTrigcache, m_pSplitcache);
	return S_SUCC;
}

void NUMfft::NUMfft_Table_free()
{
	if(m_pTrigcache != NULL)
		NUMMatrix::Free_vector(sizeof(double), m_pTrigcache, 0);

	if(m_pSplitcache != NULL)
		NUMMatrix::Free_vector(sizeof(long), m_pSplitcache, 0);
}

void NUMfft::NUMfft_forward(double *data)
{
	if (m_lN == 1)
		return;
	NUMfft_core::drftf1(m_lN, &data[1], m_pTrigcache, m_pTrigcache + m_lN, m_pSplitcache);
}

void NUMfft::NUMfft_backward(double *data)
{
	if (m_lN == 1)
		return;
	NUMfft_core::drftb1(m_lN, &data[1], m_pTrigcache, m_pTrigcache + m_lN, m_pSplitcache);
}
